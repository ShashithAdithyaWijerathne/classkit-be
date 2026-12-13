package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.SupportCase;
import lk.syntaurix.classkit.enums.SupportCaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupportCaseRepository extends JpaRepository<SupportCase, Long> {
    List<SupportCase> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<SupportCase> findByCustomerIdAndOrderNumberOrderByCreatedAtDesc(Long customerId, String orderNumber);
    Optional<SupportCase> findByIdAndCustomerId(Long id, Long customerId);
    Page<SupportCase> findByStatusOrderByCreatedAtDesc(SupportCaseStatus status, Pageable pageable);
    Page<SupportCase> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
