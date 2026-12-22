package com.eventplanner.budget.repository;

import com.eventplanner.budget.entity.BudgetItem;
import com.eventplanner.budget.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link BudgetItem} expenses and SQL aggregations.
 */
public interface BudgetItemRepository extends JpaRepository<BudgetItem, Long> {

    /**
     * Projection interface for per-category spend aggregations.
     */
    interface CategoryTotal {
        ExpenseCategory getCategory();

        BigDecimal getTotal();
    }

    /**
     * Lists all budget items for an event ordered newest first.
     *
     * @param eventId event identifier
     * @return list of expense items
     */
    List<BudgetItem> findByEventIdOrderByCreatedAtDescIdDesc(Long eventId);

    /**
     * Finds a budget item enforcing ownership through the parent event's owner.
     *
     * @param id      budget item identifier
     * @param ownerId owning user identifier
     * @return optional budget item with parent event fetched
     */
    @EntityGraph(attributePaths = "event")
    Optional<BudgetItem> findByIdAndEventOwnerId(Long id, Long ownerId);

    /**
     * Computes the exact sum of all expenses for an event in SQL.
     *
     * @param eventId event identifier
     * @return total spent as {@link BigDecimal}
     */
    @Query("select coalesce(sum(b.cost), 0) from BudgetItem b where b.event.id = :eventId")
    BigDecimal sumCostByEventId(@Param("eventId") Long eventId);

    /**
     * Aggregates total spend grouped by {@link ExpenseCategory}.
     *
     * @param eventId event identifier
     * @return category totals list
     */
    @Query("select b.category as category, sum(b.cost) as total from BudgetItem b " +
           "where b.event.id = :eventId group by b.category order by sum(b.cost) desc")
    List<CategoryTotal> totalsByCategory(@Param("eventId") Long eventId);
}
