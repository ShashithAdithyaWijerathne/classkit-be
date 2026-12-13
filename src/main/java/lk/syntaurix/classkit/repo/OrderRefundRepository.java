package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.OrderRefund;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRefundRepository extends JpaRepository<OrderRefund, Long> {
    List<OrderRefund> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    Page<OrderRefund> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
