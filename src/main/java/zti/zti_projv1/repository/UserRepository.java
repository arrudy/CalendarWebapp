package zti.zti_projv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zti.zti_projv1.model.User;
import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    List<User> findByUsernameContainingIgnoreCase(String username);
}