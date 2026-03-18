package zti.zti_projv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.User;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventGroupRepository extends JpaRepository<EventGroup, Long> {
    // Find all groups owned by a specific user
    List<EventGroup> findByOwner(User owner);

    // Find group by name and owner
    Optional<EventGroup> findByNameAndOwner(String name, User owner);

    // Find groups containing name (case-insensitive)
    List<EventGroup> findByNameContainingIgnoreCase(String name);

    // Check if group exists by name and owner
    boolean existsByNameAndOwner(String name, User owner);
}
