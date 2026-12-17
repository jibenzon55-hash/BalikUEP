package com.balikuep.match;

import com.balikuep.item.Item;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Does the AI checks in the background, so saving a post never waits for Gemini.
 * No database connection is in use while Gemini thinks.
 */
@Component
public class MatchRunner {

    /** Published by MatchService. It arrives here only after the post is really saved. */
    record CheckStarted(Long itemId, int attempt) {
    }

    private record Question(Post post, List<Post> candidates) {
    }

    private static final Logger log = LoggerFactory.getLogger(MatchRunner.class);
    private static final int MIN_SCORE = 60;

    private final MatchService service;
    private final MatchScorer scorer;
    private final MatchRepository matches;
    private final MatchCheckRepository checks;
    private final ItemRepository items;
    private final TransactionTemplate transaction;

    public MatchRunner(MatchService service, MatchScorer scorer, MatchRepository matches,
                       MatchCheckRepository checks, ItemRepository items, TransactionTemplate transaction) {
        this.service = service;
        this.scorer = scorer;
        this.matches = matches;
        this.checks = checks;
        this.items = items;
        this.transaction = transaction;
    }

    @Async
    @TransactionalEventListener
    public void run(CheckStarted started) {
        try {
            Question question = transaction.execute(status -> prepare(started));
            if (question == null) {
                return;
            }
            List<MatchScorer.Score> scores = question.candidates().isEmpty()
                    ? List.of() : scorer.score(question.post(), question.candidates());
            transaction.executeWithoutResult(status -> save(started, question, scores));
        } catch (RuntimeException ex) {
            log.warn("AI check of post {} failed: {}", started.itemId(), rootMessage(ex));
            transaction.executeWithoutResult(status -> {
                if (items.findAndLockById(started.itemId()).isPresent() && isCurrent(started)) {
                    checks.getReferenceById(started.itemId()).finish(MatchCheck.Status.FAILED);
                }
            });
        }
    }

    /** Null when the post is gone or a newer check replaced this one. */
    private Question prepare(CheckStarted started) {
        Item item = items.findById(started.itemId()).orElse(null);
        if (item == null || !isCurrent(started)) {
            return null;
        }
        return new Question(Post.from(item), service.candidates(item).stream().map(Post::from).toList());
    }

    private void save(CheckStarted started, Question question, List<MatchScorer.Score> scores) {
        // Nobody can change these posts until we are done. Always locking in the same order prevents deadlocks
        List<Long> ids = Stream.concat(Stream.of(started.itemId()), scores.stream().map(MatchScorer.Score::id))
                .sorted().toList();
        Map<Long, Item> locked = items.findAndLockAll(ids).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity()));
        Item item = locked.get(started.itemId());
        if (item == null || !isCurrent(started)) {
            return;
        }

        Map<Long, Post> sent = question.candidates().stream()
                .collect(Collectors.toMap(Post::id, Function.identity()));
        for (MatchScorer.Score score : scores) {
            Item other = locked.get(score.id());
            // If the other post changed in the meantime, its own check compares the two again
            if (other == null || !Post.from(other).equals(sent.get(score.id()))
                    || !other.getCategory().getId().equals(item.getCategory().getId())) {
                continue;
            }
            boolean lost = item.getType() == ItemType.LOST;
            Item lostItem = lost ? item : other;
            Item foundItem = lost ? other : item;
            matches.deletePair(lostItem.getId(), foundItem.getId());
            if (score.score() >= MIN_SCORE) {
                matches.save(new Match(lostItem, foundItem, score.score(), score.reason()));
            }
        }
        boolean complete = scores.size() == question.candidates().size();
        if (!complete) {
            log.warn("AI check of post {} left out some candidates", started.itemId());
        }
        checks.getReferenceById(started.itemId())
                .finish(complete ? MatchCheck.Status.DONE : MatchCheck.Status.FAILED);
    }

    private boolean isCurrent(CheckStarted started) {
        return checks.findById(started.itemId())
                .filter(check -> check.getAttempt() == started.attempt())
                .isPresent();
    }

    private static String rootMessage(Throwable ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.toString();
    }
}
