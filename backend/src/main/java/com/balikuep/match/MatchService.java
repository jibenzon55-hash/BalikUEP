package com.balikuep.match;

import com.balikuep.common.ApiException;
import com.balikuep.item.Item;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemStatus;
import com.balikuep.item.ItemType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Starts AI checks and shows their results (FR-5). MatchRunner does the checks in the background. */
@Service
public class MatchService {

    private static final Limit MAX_CANDIDATES = Limit.of(10);

    private final MatchRepository matches;
    private final MatchCheckRepository checks;
    private final ItemRepository items;
    private final MatchScorer scorer;
    private final ApplicationEventPublisher events;

    public MatchService(MatchRepository matches, MatchCheckRepository checks, ItemRepository items,
                        MatchScorer scorer, ApplicationEventPublisher events) {
        this.matches = matches;
        this.checks = checks;
        this.items = items;
        this.scorer = scorer;
        this.events = events;
    }

    /**
     * Call this after a post is created or its text changed, in the same transaction.
     * Old matches no longer count. The new check starts once the transaction is saved.
     */
    @Transactional
    public void check(Item item) {
        // Saves the post first, because the check refers to it
        items.flush();
        matches.deleteByItem(item.getId());
        start(item);
    }

    /**
     * Call this after an administrator restored a post, in the same transaction. Posts made while it was
     * hidden were not compared with it. Its old matches still count, because every edit removes them.
     */
    @Transactional
    public void checkRestored(Item item) {
        if (canMatch(item)) {
            start(item);
        }
    }

    /** The matches of a post, for its owner. A check that failed or never ran starts again. */
    @Transactional
    public MatchList forOwner(Long itemId, Long userId) {
        // The lock stops two visits from starting the same check
        Item item = items.findAndLockById(itemId).orElseThrow(MatchService::notFound);
        if (!item.isOwnedBy(userId)) {
            throw item.isHidden() ? notFound()
                    : new ApiException(HttpStatus.FORBIDDEN, "Only the person who posted this can see its matches.");
        }
        if (!canMatch(item)) {
            return new MatchList(MatchList.Status.DONE, List.of(), List.of());
        }

        MatchCheck check = checks.findById(itemId).orElse(null);
        if (scorer.isAvailable() && (check == null || check.needsRetry())) {
            check = start(item);
        }
        MatchList.Status status = MatchList.Status.of(check);
        List<MatchResponse> found = matches.findVisibleByItem(itemId).stream()
                .map(match -> MatchResponse.from(match, item.getType(), userId))
                .toList();
        // Without an answer from the AI, the same category is the next best thing (FR-5.5)
        boolean fallback = found.isEmpty() && status != MatchList.Status.DONE;
        return new MatchList(status, found,
                fallback ? candidates(item).stream().map(other -> MatchResponse.summary(other, userId)).toList()
                        : List.of());
    }

    /** The matches of all posts of one person, by the ID of their own post. Best matches come first. */
    @Transactional(readOnly = true)
    public Map<Long, List<MatchResponse>> forMyPosts(Long userId) {
        Map<Long, List<MatchResponse>> result = new HashMap<>();
        for (Match match : matches.findVisibleByOwner(userId)) {
            Item mine = match.getLostItem().isOwnedBy(userId) ? match.getLostItem() : match.getFoundItem();
            if (canMatch(mine)) {
                result.computeIfAbsent(mine.getId(), id -> new ArrayList<>())
                        .add(MatchResponse.from(match, mine.getType(), userId));
            }
        }
        return result;
    }

    /**
     * Up to 10 open posts of the opposite type in the same category, closest dates first. An item can't be
     * found before it was lost (FR-5.1). A person's own posts are left out, because they can't claim them.
     */
    List<Item> candidates(Item item) {
        Long category = item.getCategory().getId();
        Long owner = item.getOwner().getId();
        return item.getType() == ItemType.LOST
                ? items.findFoundSince(item.getItemDate(), category, owner, MAX_CANDIDATES)
                : items.findLostUntil(item.getItemDate(), category, owner, MAX_CANDIDATES);
    }

    static boolean canMatch(Item item) {
        return item.getStatus() == ItemStatus.OPEN && !item.isHidden();
    }

    private MatchCheck start(Item item) {
        MatchCheck check = checks.findById(item.getId()).orElseGet(() -> new MatchCheck(item.getId()));
        boolean run = scorer.isAvailable() && canMatch(item);
        check.next(run ? MatchCheck.Status.RUNNING : MatchCheck.Status.FAILED);
        checks.save(check);
        if (run) {
            events.publishEvent(new MatchRunner.CheckStarted(item.getId(), check.getAttempt()));
        }
        return check;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "This post doesn't exist or was removed.");
    }
}
