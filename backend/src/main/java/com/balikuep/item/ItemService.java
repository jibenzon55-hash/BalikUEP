package com.balikuep.item;

import com.balikuep.category.Category;
import com.balikuep.category.CategoryRepository;
import com.balikuep.claim.ClaimRepository;
import com.balikuep.claim.ClaimStatus;
import com.balikuep.common.ApiException;
import com.balikuep.common.PageResponse;
import com.balikuep.match.MatchResponse;
import com.balikuep.match.MatchService;
import com.balikuep.photo.Photo;
import com.balikuep.photo.PhotoStorage;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The rules for posts. Photos are uploaded before a transaction starts,
 * so a slow upload never keeps a database connection busy.
 */
@Service
public class ItemService {

    private static final int PAGE_SIZE = 12;
    /** Keeps a made-up page number from overflowing the query. */
    private static final int LAST_PAGE = 1_000_000;
    /** The server runs on UTC, where the date changes 8 hours later than on campus. */
    private static final ZoneId CAMPUS_TIME = ZoneId.of("Asia/Manila");

    private final ItemRepository items;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final ClaimRepository claims;
    private final MatchService matching;
    private final PhotoStorage photos;
    private final TransactionTemplate transaction;

    public ItemService(ItemRepository items, CategoryRepository categories, UserRepository users,
                       ClaimRepository claims, MatchService matching, PhotoStorage photos,
                       TransactionTemplate transaction) {
        this.items = items;
        this.categories = categories;
        this.users = users;
        this.claims = claims;
        this.matching = matching;
        this.photos = photos;
        this.transaction = transaction;
    }

    public ItemPage search(ItemSearch search, int page, Long viewerId) {
        if (search.from() != null && search.to() != null && search.to().isBefore(search.from())) {
            throw ApiException.field("to", "The end date is before the start date.");
        }
        Sort newestFirst = Sort.by(Sort.Direction.DESC, "createdAt", "id");
        Page<Item> found = items.findAll(search.toSpecification(),
                PageRequest.of(Math.clamp(page, 1, LAST_PAGE) - 1, PAGE_SIZE, newestFirst));
        return new ItemPage(
                found.map(item -> ItemResponse.from(item, viewerId)).getContent(),
                found.getNumber() + 1, found.getTotalPages(), found.getTotalElements());
    }

    /** Every post on the site, for administrators (FR-6.1). */
    public PageResponse<AdminItemResponse> searchAll(AdminItemSearch search, int page, Long adminId) {
        Page<Item> found = items.findAll(search.toSpecification(), PageResponse.newestFirst(page));
        return PageResponse.from(found.map(item -> AdminItemResponse.from(item, adminId)));
    }

    /** Hides or restores a post, for administrators (FR-6.2). Its claims and matches stay in the database. */
    public AdminItemResponse setHidden(Long id, boolean hidden, Long adminId) {
        return transaction.execute(status -> {
            Item item = items.findAndLockById(id).orElseThrow(ItemService::notFound);
            boolean restored = item.isHidden() && !hidden;
            item.setHidden(hidden);
            if (restored) {
                matching.checkRestored(item);
            }
            return AdminItemResponse.from(item, adminId);
        });
    }

    public List<ItemResponse> mine(Long userId) {
        Map<Long, Long> pendingClaims = claims.countPendingByItem(userId).stream().collect(Collectors.toMap(
                ClaimRepository.PendingClaims::getItemId, ClaimRepository.PendingClaims::getTotal));
        Map<Long, List<MatchResponse>> matches = matching.forMyPosts(userId);
        return items.findByOwnerIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(item -> ItemResponse.forMyPosts(item, pendingClaims.getOrDefault(item.getId(), 0L),
                        matches.getOrDefault(item.getId(), List.of())))
                .toList();
    }

    /** A hidden post exists only for its owner and administrators. */
    public ItemResponse view(Long id, Long viewerId, boolean admin) {
        return items.findWithCategoryById(id)
                .filter(item -> !item.isHidden() || admin || item.isOwnedBy(viewerId))
                .map(item -> admin ? ItemResponse.forAdmin(item, viewerId) : ItemResponse.from(item, viewerId))
                .orElseThrow(ItemService::notFound);
    }

    public ItemResponse create(ItemRequest request, MultipartFile file, Long userId) {
        User owner = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in to continue."));
        Category category = check(request, request.type());
        if (request.type() == ItemType.FOUND && isEmpty(file)) {
            throw photoRequired();
        }

        Photo photo = isEmpty(file) ? null : photos.upload(file);
        Item saved = saveOrDeletePhoto(photo, () -> transaction.execute(status -> {
            Item item = items.save(new Item(owner, request, category, photo));
            matching.check(item);
            return item;
        }));
        return ItemResponse.from(saved, userId);
    }

    /** Keeps the current photo unless there is a new one or the owner removes it. */
    public ItemResponse edit(Long id, ItemRequest request, MultipartFile file, boolean removePhoto, Long userId) {
        Item current = requireOwner(items.findWithCategoryById(id), userId);
        if (request.type() != current.getType()) {
            throw ApiException.field("type", "A post can't change between lost and found. Create a new post instead.");
        }
        Category category = check(request, current.getType());
        boolean losesPhoto = isEmpty(file) && (removePhoto || current.getPhotoId() == null);
        if (current.getType() == ItemType.FOUND && losesPhoto) {
            throw photoRequired();
        }

        Photo photo = isEmpty(file) ? null : photos.upload(file);
        record Result(ItemResponse item, String oldPhotoId) {
        }
        Result result = saveOrDeletePhoto(photo, () -> transaction.execute(status -> {
            // Read the post again. It may have changed while the photo was uploading
            Item item = requireOwner(items.findAndLockById(id), userId);
            checkQuestion(item, request);
            String oldPhotoId = null;
            if (photo != null || removePhoto) {
                oldPhotoId = item.getPhotoId();
                item.setPhoto(photo);
            }
            boolean recheck = item.matchesDifferently(request, category);
            item.edit(request, category);
            if (recheck) {
                matching.check(item);
            }
            return new Result(ItemResponse.from(item, userId), oldPhotoId);
        }));
        photos.delete(result.oldPhotoId());
        return result.item();
    }

    public void delete(Long id, Long userId) {
        String photoId = transaction.execute(status -> {
            Item item = requireOwner(items.findAndLockById(id), userId);
            // These two statuses mean that a claim was approved or completed (FR-2.4)
            if (item.getStatus() == ItemStatus.RESERVED || item.getStatus() == ItemStatus.RETURNED) {
                throw new ApiException(HttpStatus.CONFLICT, "A post with an approved claim can't be deleted.");
            }
            items.delete(item);
            return item.getPhotoId();
        });
        photos.delete(photoId);
    }

    public ItemResponse resolve(Long id, Long userId) {
        return transaction.execute(status -> {
            Item item = requireOwner(items.findAndLockById(id), userId);
            if (item.getType() != ItemType.LOST) {
                throw new ApiException(HttpStatus.CONFLICT, "Only a lost post can be marked as resolved.");
            }
            item.setStatus(ItemStatus.RESOLVED);
            return ItemResponse.from(item, userId);
        });
    }

    /** The checks that the annotations in ItemRequest can't do. Returns the chosen category. */
    private Category check(ItemRequest request, ItemType type) {
        if (request.date().isAfter(LocalDate.now(CAMPUS_TIME))) {
            throw ApiException.field("date", "The date can't be in the future.");
        }
        if (type == ItemType.FOUND && !StringUtils.hasText(request.verificationQuestion())) {
            throw ApiException.field("verificationQuestion", "Enter a question that only the real owner can answer.");
        }
        return categories.findById(request.categoryId())
                .orElseThrow(ItemService::categoryMissing);
    }

    /** The answers people already gave must still fit the question. */
    private void checkQuestion(Item item, ItemRequest request) {
        if (item.getType() == ItemType.FOUND
                && !Objects.equals(item.getVerificationQuestion(), request.verificationQuestion())
                && claims.existsByItemIdAndStatusIn(item.getId(), ClaimStatus.ACTIVE)) {
            throw ApiException.field("verificationQuestion",
                    "Someone already answered this question, so it can't change while their claim is active.");
        }
    }

    private static Item requireOwner(Optional<Item> found, Long userId) {
        Item item = found.orElseThrow(ItemService::notFound);
        if (item.isOwnedBy(userId)) {
            return item;
        }
        throw item.isHidden() ? notFound()
                : new ApiException(HttpStatus.FORBIDDEN, "You can change only your own posts.");
    }

    /** Runs the save. If it fails, the photo that was just uploaded is not needed. */
    private <T> T saveOrDeletePhoto(Photo photo, Supplier<T> save) {
        try {
            return save.get();
        } catch (RuntimeException ex) {
            if (photo != null) {
                photos.delete(photo.id());
            }
            // An administrator deleted the category in the meantime
            throw ex instanceof DataIntegrityViolationException ? categoryMissing() : ex;
        }
    }

    private static boolean isEmpty(MultipartFile file) {
        return file == null || file.isEmpty();
    }

    private static ApiException photoRequired() {
        return ApiException.field("photo", "Add a photo of the item you found.");
    }

    private static ApiException categoryMissing() {
        return ApiException.field("categoryId", "Choose a category from the list.");
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "This post doesn't exist or was removed.");
    }
}
