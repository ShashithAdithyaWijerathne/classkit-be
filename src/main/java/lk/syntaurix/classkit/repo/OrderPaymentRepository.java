package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.OrderPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderPaymentRepository extends JpaRepository<OrderPayment, Long> {
    List<OrderPayment> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    Page<OrderPayment> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
