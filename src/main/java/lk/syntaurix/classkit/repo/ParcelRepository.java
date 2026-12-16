package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.enums.ParcelStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParcelRepository extends JpaRepository<Parcel, Long> {
    Optional<Parcel> findByParcelNumber(String parcelNumber);
    List<Parcel> findByOrderIdOrderByIdAsc(Long orderId);
    long countByStatusIn(List<ParcelStatus> statuses);

    @Query("""
            SELECT p FROM Parcel p
            WHERE (:status IS NULL OR p.status = :status)
              AND (:q IS NULL OR LOWER(p.parcelNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.order.orderNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.trackingReference, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Parcel> searchAdmin(@Param("status") ParcelStatus status, @Param("q") String q, Pageable pageable);
}
