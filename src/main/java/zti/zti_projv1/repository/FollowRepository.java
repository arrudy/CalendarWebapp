package zti.zti_projv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zti.zti_projv1.model.Follow;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.User;


import java.util.List;
import java.util.Optional;

public interface FollowRepository extends JpaRepository<Follow, Long> {
    List<Follow> findByEventGroup(EventGroup eventGroup);
    List<Follow> findByUser(User user);
    boolean existsByUserAndEventGroup(User user, EventGroup eventGroup);
    void deleteByUserAndEventGroup(User user, EventGroup eventGroup);

    Optional<Follow> findByUserAndEventGroup(User user, EventGroup group);
    List<Follow> findByUserId(Long userId);
    List<Follow> findByEventGroupId(Long groupId);
    boolean existsByUserIdAndEventGroupId(Long userId, Long groupId);
    void deleteByUserIdAndEventGroupId(Long userId, Long groupId);
}