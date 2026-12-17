package com.balikuep.item;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The entity graphs load each category in the same query as its item, and for long lists also the owner. */
public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @Override
    @EntityGraph(attributePaths = {"category", "owner"})
    Page<Item> findAll(Specification<Item> search, Pageable page);

    @EntityGraph(attributePaths = "category")
    List<Item> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    @EntityGraph(attributePaths = "category")
    Optional<Item> findWithCategoryById(Long id);

    long countByStatus(ItemStatus status);

    long countByStatusAndHiddenFalse(ItemStatus status);

    long countByCategoryId(Long categoryId);

    /** Other requests that change the same item wait until this transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from Item item where item.id = :id")
    Optional<Item> findAndLockById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from Item item where item.id in :ids order by item.id")
    List<Item> findAndLockAll(Collection<Long> ids);

    /** The found posts that could be an item lost on this date (FR-5.1). */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select item from Item item
            where item.type = com.balikuep.item.ItemType.FOUND and item.itemDate >= :date
            and item.category.id = :categoryId and item.owner.id <> :ownerId
            and item.status = com.balikuep.item.ItemStatus.OPEN and item.hidden = false
            order by item.itemDate, item.id desc""")
    List<Item> findFoundSince(LocalDate date, Long categoryId, Long ownerId, Limit limit);

    /** The lost posts that could be an item found on this date (FR-5.1). */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select item from Item item
            where item.type = com.balikuep.item.ItemType.LOST and item.itemDate <= :date
            and item.category.id = :categoryId and item.owner.id <> :ownerId
            and item.status = com.balikuep.item.ItemStatus.OPEN and item.hidden = false
            order by item.itemDate desc, item.id desc""")
    List<Item> findLostUntil(LocalDate date, Long categoryId, Long ownerId, Limit limit);
}
