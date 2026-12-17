package com.balikuep.claim;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The entity graphs load the item and both people in the same query as the claim. */
public interface ClaimRepository extends JpaRepository<Claim, Long> {

    @EntityGraph(attributePaths = {"item.owner", "claimant"})
    List<Claim> findByItemIdOrderByCreatedAtDescIdDesc(Long itemId);

    @EntityGraph(attributePaths = {"item.owner", "claimant"})
    List<Claim> findByClaimantIdOrderByCreatedAtDescIdDesc(Long claimantId);

    @Override
    @EntityGraph(attributePaths = {"item.owner", "claimant"})
    Page<Claim> findAll(Pageable page);

    @EntityGraph(attributePaths = {"item.owner", "claimant"})
    Page<Claim> findByStatus(ClaimStatus status, Pageable page);

    long countByStatus(ClaimStatus status);

    List<Claim> findByItemIdAndStatus(Long itemId, ClaimStatus status);

    boolean existsByItemIdAndStatusIn(Long itemId, Collection<ClaimStatus> statuses);

    boolean existsByItemIdAndClaimantIdAndStatusIn(Long itemId, Long claimantId, Collection<ClaimStatus> statuses);

    @Query("select claim.item.id from Claim claim where claim.id = :id")
    Optional<Long> findItemId(Long id);

    /** The number of pending claims on each of a person's posts. Posts without any are left out. */
    @Query("""
            select claim.item.id as itemId, count(claim) as total from Claim claim
            where claim.item.owner.id = :ownerId and claim.status = com.balikuep.claim.ClaimStatus.PENDING
            group by claim.item.id""")
    List<PendingClaims> countPendingByItem(Long ownerId);

    interface PendingClaims {
        Long getItemId();

        Long getTotal();
    }
}
