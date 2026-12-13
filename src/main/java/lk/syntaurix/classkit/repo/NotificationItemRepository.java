package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.NotificationItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationItemRepository extends JpaRepository<NotificationItem, Long> {
    Page<NotificationItem> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);
    Optional<NotificationItem> findByIdAndCustomerId(Long id, Long customerId);
    long countByCustomerIdAndReadFalse(Long customerId);
}
