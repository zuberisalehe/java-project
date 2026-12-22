package com.eventplanner.event.repository;

import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Event} persistence and ownership-scoped search.
 */
public interface EventRepository extends JpaRepository<Event, Long> {

    /**
     * Retrieves an event only if it belongs to the specified owner.
     *
     * @param id      event identifier
     * @param ownerId owning user identifier
     * @return optional owned event
     */
    Optional<Event> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Counts all events owned by a user.
     *
     * @param ownerId owner identifier
     * @return total events count
     */
    long countByOwnerId(Long ownerId);

    /**
     * Counts upcoming and ongoing events (date >= today) for a user.
     *
     * @param ownerId owner identifier
     * @param today   reference date in business time zone
     * @return count of active/upcoming events
     */
    long countByOwnerIdAndEventDateGreaterThanEqual(Long ownerId, LocalDate today);

    /**
     * Finds the nearest upcoming or ongoing event for dashboard countdown calculation.
     *
     * @param ownerId owner identifier
     * @param today   reference date in business time zone
     * @return optional next event
     */
    Optional<Event> findFirstByOwnerIdAndEventDateGreaterThanEqualOrderByEventDateAsc(Long ownerId, LocalDate today);

    /**
     * Searches and filters owner-scoped events with derived status date matching.
     *
     * @param ownerId    owning user identifier
     * @param keyword    optional title or location keyword
     * @param type       optional event type filter
     * @param statusName optional derived status name ({@code UPCOMING}, {@code ONGOING}, {@code COMPLETED})
     * @param fromDate   optional inclusive start date
     * @param toDate     optional inclusive end date
     * @param today      current date in {@code Africa/Dar_es_Salaam}
     * @param pageable   pagination parameters
     * @return paginated matching events
     */
    @Query("""
            select e from Event e
            where e.owner.id = :ownerId
              and (:keyword is null or lower(e.title) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(e.location, '')) like lower(concat('%', :keyword, '%')))
              and (:type is null or e.type = :type)
              and (:fromDate is null or e.eventDate >= :fromDate)
              and (:toDate is null or e.eventDate <= :toDate)
              and (:statusName is null
                   or (:statusName = 'UPCOMING' and e.eventDate > :today)
                   or (:statusName = 'ONGOING' and e.eventDate = :today)
                   or (:statusName = 'COMPLETED' and e.eventDate < :today))
            order by e.eventDate asc, e.id asc
            """)
    Page<Event> searchOwnerEvents(
            @Param("ownerId") Long ownerId,
            @Param("keyword") String keyword,
            @Param("type") EventType type,
            @Param("statusName") String statusName,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("today") LocalDate today,
            Pageable pageable
    );
}
