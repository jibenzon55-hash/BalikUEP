package com.balikuep.match;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Both lists leave out posts that are hidden or finished, the same as the search does.
 * They load both items and their categories in the same query.
 */
public interface MatchRepository extends JpaRepository<Match, Long> {

    String VISIBLE = """
             and match.lostItem.hidden = false and match.foundItem.hidden = false
            and match.lostItem.status = com.balikuep.item.ItemStatus.OPEN
            and match.foundItem.status in (com.balikuep.item.ItemStatus.OPEN, com.balikuep.item.ItemStatus.RESERVED)
            order by match.score desc, match.id desc""";

    @EntityGraph(attributePaths = {"lostItem.category", "foundItem.category"})
    @Query("select match from Match match where (match.lostItem.id = :itemId or match.foundItem.id = :itemId)"
            + VISIBLE)
    List<Match> findVisibleByItem(Long itemId);

    @EntityGraph(attributePaths = {"lostItem.category", "foundItem.category"})
    @Query("select match from Match match where (match.lostItem.owner.id = :ownerId or match.foundItem.owner.id = :ownerId)"
            + VISIBLE)
    List<Match> findVisibleByOwner(Long ownerId);

    @Modifying
    @Query("delete from Match match where match.lostItem.id = :itemId or match.foundItem.id = :itemId")
    void deleteByItem(Long itemId);

    @Modifying
    @Query("delete from Match match where match.lostItem.id = :lostId and match.foundItem.id = :foundId")
    void deletePair(Long lostId, Long foundId);
}
