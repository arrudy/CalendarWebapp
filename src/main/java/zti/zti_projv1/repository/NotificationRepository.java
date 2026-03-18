package zti.zti_projv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zti.zti_projv1.model.Notification;
import zti.zti_projv1.model.User;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUser_IdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByUser_IdAndReadOrderByCreatedAtDesc(Long userId, boolean read);
    long countByUser_IdAndRead(Long userId, boolean read);
    List<Notification> findByUserAndReadFalse(User user);

    List<Notification> findByUser_IdOrderByCreatedAtAsc(Long id);
}
