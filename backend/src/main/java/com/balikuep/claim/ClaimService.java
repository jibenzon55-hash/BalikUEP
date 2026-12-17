package com.balikuep.claim;

import com.balikuep.common.ApiException;
import com.balikuep.common.PageResponse;
import com.balikuep.item.Item;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemStatus;
import com.balikuep.item.ItemType;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The rules for claims (FR-4). Every change locks the item first, so two people
 * can't decide about the same item at the same moment.
 */
@Service
public class ClaimService {

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final UserRepository users;

    public ClaimService(ClaimRepository claims, ItemRepository items, UserRepository users) {
        this.claims = claims;
        this.items = items;
        this.users = users;
    }

    /** The verification question, for someone who is about to claim the item. */
    @Transactional(readOnly = true)
    public String question(Long itemId, Long userId) {
        Item item = items.findById(itemId).orElseThrow(ClaimService::itemNotFound);
        checkCanClaim(item, userId);
        return item.getVerificationQuestion();
    }

    @Transactional
    public ClaimResponse submit(Long itemId, ClaimRequest request, Long userId) {
        User claimant = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in to continue."));
        Item item = lockItem(itemId);
        checkCanClaim(item, userId);
        return ClaimResponse.forClaimant(claims.save(new Claim(item, claimant, request.answer())));
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> mine(Long userId) {
        return claims.findByClaimantIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(ClaimResponse::forClaimant)
                .toList();
    }

    /** The claims that the finder of an item received. */
    @Transactional(readOnly = true)
    public List<ClaimResponse> received(Long itemId, Long viewerId, boolean admin) {
        Item item = items.findById(itemId).orElseThrow(ClaimService::itemNotFound);
        requireFinderOrAdmin(item, viewerId, admin);
        return claims.findByItemIdOrderByCreatedAtDescIdDesc(itemId).stream()
                .map(claim -> respond(claim, viewerId, admin))
                .toList();
    }

    /** Every claim on the site, for administrators (FR-6.1). A null status means all of them. */
    @Transactional(readOnly = true)
    public PageResponse<ClaimResponse> all(ClaimStatus status, int page, Long adminId) {
        PageRequest request = PageResponse.newestFirst(page);
        Page<Claim> found = status == null ? claims.findAll(request) : claims.findByStatus(status, request);
        return PageResponse.from(found.map(claim -> ClaimResponse.forAdmin(claim, adminId)));
    }

    /** Reserves the item. Other pending claims stay as they are. */
    @Transactional
    public ClaimResponse approve(Long id, Long userId, boolean admin) {
        Claim claim = lockForDecision(id, userId, admin, ClaimStatus.PENDING);
        if (claim.getItem().getStatus() != ItemStatus.OPEN) {
            throw conflict("Another claim on this item is already approved.");
        }
        claim.decide(ClaimStatus.APPROVED, users.getReferenceById(userId), null);
        claim.getItem().setStatus(ItemStatus.RESERVED);
        return respond(claim, userId, admin);
    }

    @Transactional
    public ClaimResponse reject(Long id, RejectRequest request, Long userId, boolean admin) {
        Claim claim = lockForDecision(id, userId, admin, ClaimStatus.PENDING);
        claim.decide(ClaimStatus.REJECTED, users.getReferenceById(userId), request.reason());
        return respond(claim, userId, admin);
    }

    /** The handover did not happen, so the item opens again. */
    @Transactional
    public ClaimResponse cancel(Long id, Long userId, boolean admin) {
        Claim claim = lockForDecision(id, userId, admin, ClaimStatus.APPROVED);
        claim.decide(ClaimStatus.CANCELLED, users.getReferenceById(userId), null);
        claim.getItem().setStatus(ItemStatus.OPEN);
        return respond(claim, userId, admin);
    }

    /** The item is back with its owner, so nobody else can receive it. */
    @Transactional
    public ClaimResponse complete(Long id, Long userId, boolean admin) {
        Claim claim = lockForDecision(id, userId, admin, ClaimStatus.APPROVED);
        claim.decide(ClaimStatus.COMPLETED, users.getReferenceById(userId), null);
        claim.getItem().setStatus(ItemStatus.RETURNED);
        claims.findByItemIdAndStatus(claim.getItem().getId(), ClaimStatus.PENDING)
                .forEach(other -> other.decide(ClaimStatus.REJECTED, null, "The item was returned to someone else."));
        return respond(claim, userId, admin);
    }

    private void checkCanClaim(Item item, Long userId) {
        if (item.isOwnedBy(userId)) {
            throw conflict("You can't claim your own post.");
        }
        if (item.isHidden()) {
            throw itemNotFound();
        }
        if (item.getType() != ItemType.FOUND) {
            throw conflict("Only a found item can be claimed.");
        }
        if (claims.existsByItemIdAndClaimantIdAndStatusIn(item.getId(), userId, ClaimStatus.ACTIVE)) {
            throw conflict("You already have an active claim on this item.");
        }
        if (item.getStatus() != ItemStatus.OPEN) {
            throw conflict(item.getStatus() == ItemStatus.RETURNED
                    ? "This item was already returned."
                    : "This item is reserved for someone else.");
        }
    }

    /** Locks the item, then reads the claim, so the claim can't be out of date. */
    private Claim lockForDecision(Long id, Long userId, boolean admin, ClaimStatus expected) {
        Item item = lockItem(claims.findItemId(id).orElseThrow(ClaimService::claimNotFound));
        Claim claim = claims.findById(id).orElseThrow(ClaimService::claimNotFound);
        requireFinderOrAdmin(item, userId, admin);
        if (claim.isBy(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can't decide your own claim.");
        }
        if (claim.getStatus() != expected) {
            throw conflict(expected == ClaimStatus.PENDING
                    ? "This claim was already decided. Reload the page."
                    : "This claim is not approved. Reload the page.");
        }
        return claim;
    }

    private Item lockItem(Long id) {
        return items.findAndLockById(id).orElseThrow(ClaimService::itemNotFound);
    }

    private static void requireFinderOrAdmin(Item item, Long userId, boolean admin) {
        if (!admin && !item.isOwnedBy(userId)) {
            throw item.isHidden() ? itemNotFound()
                    : new ApiException(HttpStatus.FORBIDDEN, "Only the person who found this item can do this.");
        }
    }

    private static ClaimResponse respond(Claim claim, Long viewerId, boolean admin) {
        return admin ? ClaimResponse.forAdmin(claim, viewerId) : ClaimResponse.forFinder(claim);
    }

    private static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    private static ApiException itemNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "This post doesn't exist or was removed.");
    }

    private static ApiException claimNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "This claim doesn't exist or was removed.");
    }
}
