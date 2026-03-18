package zti.zti_projv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import zti.zti_projv1.model.Event;
import zti.zti_projv1.model.EventGroup;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    // Find all events in a specific group
    List<Event> findByGroup(EventGroup group);

    // Find events by name (case-insensitive)
    List<Event> findByNameContainingIgnoreCase(String name);

    // Find upcoming events (start date is in the future)
    @Query("SELECT e FROM Event e WHERE e.startDate > CURRENT_TIMESTAMP ORDER BY e.startDate ASC")
    List<Event> findUpcomingEvents();

    // Find events between dates
    List<Event> findByStartDateBetweenOrderByStartDateAsc(LocalDateTime start, LocalDateTime end);

    // Find events in a group between dates
    List<Event> findByGroupAndStartDateBetweenOrderByStartDateAsc(
            EventGroup group,
            LocalDateTime start,
            LocalDateTime end
    );

    // Find ongoing events
    @Query("SELECT e FROM Event e WHERE CURRENT_TIMESTAMP BETWEEN e.startDate AND e.endDate")
    List<Event> findOngoingEvents();
}
