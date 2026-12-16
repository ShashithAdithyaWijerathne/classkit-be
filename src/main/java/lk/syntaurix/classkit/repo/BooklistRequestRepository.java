package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.BooklistRequest;
import lk.syntaurix.classkit.enums.BooklistStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BooklistRequestRepository extends JpaRepository<BooklistRequest, Long> {
    Page<BooklistRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);
    Optional<BooklistRequest> findByIdAndCustomerId(Long id, Long customerId);
    long countByStatusIn(List<BooklistStatus> statuses);

    @Query("""
            SELECT b FROM BooklistRequest b
            WHERE (:status IS NULL OR b.status = :status)
              AND (:q IS NULL OR LOWER(b.requestNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(b.gradeLabel) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(b.customer.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR b.customer.mobileNumber LIKE CONCAT('%', :q, '%'))
            """)
    Page<BooklistRequest> searchAdmin(@Param("status") BooklistStatus status, @Param("q") String q, Pageable pageable);
}
