package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByMobileNumber(String mobileNumber);
    Optional<Customer> findByEmailIgnoreCase(String email);

    @Query("""
            SELECT c FROM Customer c
            WHERE (:q IS NULL OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR c.mobileNumber LIKE CONCAT('%', :q, '%')
               OR LOWER(COALESCE(c.email, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Customer> search(@Param("q") String q, Pageable pageable);
}
