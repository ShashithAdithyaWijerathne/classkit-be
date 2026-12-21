package lk.syntaurix.classkit.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findLockedByOrderNumber(String orderNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findLockedByOrderNumberAndCustomerId(String orderNumber, Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = (select p.order.id from Parcel p where p.id = :parcelId)")
    Optional<Order> findLockedByParcelId(@Param("parcelId") Long parcelId);

    Optional<Order> findByOrderNumber(String orderNumber);
    Optional<Order> findByOrderNumberAndCustomerId(String orderNumber, Long customerId);
    Page<Order> findByCustomerIdOrderByPlacedAtDesc(Long customerId, Pageable pageable);
    long countByStatus(OrderStatus status);

    @Query("""
            SELECT o FROM Order o
            WHERE (:status IS NULL OR o.status = :status)
              AND (:paymentStatus IS NULL OR o.paymentStatus = :paymentStatus)
              AND (:q IS NULL OR LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR o.deliveryContactMobile LIKE CONCAT('%', :q, '%')
                   OR LOWER(o.deliveryRecipientName) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:fromInstant IS NULL OR o.placedAt >= :fromInstant)
              AND (:toInstant IS NULL OR o.placedAt <= :toInstant)
            """)
    Page<Order> searchAdmin(
            @Param("status") OrderStatus status,
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("q") String q,
            @Param("fromInstant") Instant fromInstant,
            @Param("toInstant") Instant toInstant,
            Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.placedAt >= :fromInstant AND o.placedAt <= :toInstant")
    List<Order> findInPeriod(@Param("fromInstant") Instant fromInstant, @Param("toInstant") Instant toInstant);
}
