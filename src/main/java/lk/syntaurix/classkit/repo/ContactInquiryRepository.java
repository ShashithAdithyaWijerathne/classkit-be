package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.ContactInquiry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactInquiryRepository extends JpaRepository<ContactInquiry, Long> {
    Page<ContactInquiry> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
