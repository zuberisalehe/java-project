package com.eventplanner.guest.repository;

import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Guest} records, RSVP lookups, and status aggregations.
 */
public interface GuestRepository extends JpaRepository<Guest, Long> {

    /**
     * Projection interface for per-status guest and headcount counts.
     */
    interface StatusCount {
        RsvpStatus getStatus();

        long getGuests();

        long getHeads();
    }

    /**
     * Loads a guest and parent event by public UUID v4 RSVP token.
     *
     * @param rsvpToken unique 36-char UUID token
     * @return optional guest with event loaded
     */
    @EntityGraph(attributePaths = "event")
    Optional<Guest> findByRsvpToken(String rsvpToken);

    /**
     * Finds a guest enforcing ownership through the parent event's owner.
     *
     * @param id      guest identifier
     * @param ownerId owning user identifier
     * @return optional guest with event loaded
     */
    @EntityGraph(attributePaths = "event")
    Optional<Guest> findByIdAndEventOwnerId(Long id, Long ownerId);

    /**
     * Checks whether a normalized phone already exists for the specified event.
     *
     * @param eventId event identifier
     * @param phone   normalized {@code +255...} phone number
     * @return true if duplicate phone exists in event
     */
    boolean existsByEventIdAndPhone(Long eventId, String phone);

    /**
     * Checks whether another guest in the same event uses the normalized phone.
     *
     * @param eventId event identifier
     * @param phone   normalized {@code +255...} phone number
     * @param id      excluded guest identifier
     * @return true if another guest already has that phone
     */
    boolean existsByEventIdAndPhoneAndIdNot(Long eventId, String phone, Long id);

    /**
     * Returns all non-null phone numbers currently registered for an event (used during bulk CSV import).
     *
     * @param eventId event identifier
     * @return list of normalized phone strings
     */
    @Query("select g.phone from Guest g where g.event.id = :eventId and g.phone is not null")
    List<String> findPhonesByEventId(@Param("eventId") Long eventId);

    /**
     * Searches and filters guests within an event using server-side pagination.
     *
     * @param eventId  event identifier
     * @param keyword  optional name or phone search text
     * @param status   optional RSVP status filter
     * @param pageable pagination metadata
     * @return paginated guest slice
     */
    @Query("""
            select g from Guest g
            where g.event.id = :eventId
              and (:keyword is null or lower(g.fullName) like lower(concat('%', :keyword, '%'))
                   or coalesce(g.phone, '') like concat('%', :keyword, '%'))
              and (:status is null or g.status = :status)
            order by g.fullName asc, g.id asc
            """)
    Page<Guest> searchGuests(
            @Param("eventId") Long eventId,
            @Param("keyword") String keyword,
            @Param("status") RsvpStatus status,
            Pageable pageable
    );

    /**
     * Retrieves all guests for an event optionally filtered by status for PDF/Excel export.
     *
     * @param eventId event identifier
     * @param status  optional status filter
     * @return ordered list of guests
     */
    @Query("""
            select g from Guest g
            where g.event.id = :eventId
              and (:status is null or g.status = :status)
            order by g.fullName asc, g.id asc
            """)
    List<Guest> findForExport(@Param("eventId") Long eventId, @Param("status") RsvpStatus status);

    /**
     * Aggregates guest counts and total headcounts grouped by {@link RsvpStatus}.
     *
     * @param eventId event identifier
     * @return list of per-status projections
     */
    @Query("select g.status as status, count(g) as guests, coalesce(sum(g.partySize), 0) as heads " +
           "from Guest g where g.event.id = :eventId group by g.status")
    List<StatusCount> countByStatus(@Param("eventId") Long eventId);

    /**
     * Counts guests with a given status across all events owned by a user.
     *
     * @param ownerId owning user identifier
     * @param status  target RSVP status
     * @return total matching guest count
     */
    long countByEventOwnerIdAndStatus(Long ownerId, RsvpStatus status);

    /**
     * Counts all guests across the platform that have responded (status != PENDING).
     *
     * @param status excluded status ({@code PENDING})
     * @return total responded guest count
     */
    long countByStatusNot(RsvpStatus status);

    /**
     * Finds guests matching any of the given statuses for an event (used for bulk reminders).
     *
     * @param eventId  event identifier
     * @param statuses target statuses
     * @return matching guests
     */
    List<Guest> findByEventIdAndStatusIn(Long eventId, Collection<RsvpStatus> statuses);

    /**
     * Finds selected guests only when they still need an RSVP reminder.
     *
     * @param eventId  owning event
     * @param ids      selected guest identifiers
     * @param statuses reminder-eligible RSVP statuses
     * @return matching pending or maybe guests
     */
    List<Guest> findByEventIdAndIdInAndStatusIn(
            Long eventId, Collection<Long> ids, Collection<RsvpStatus> statuses);
}
