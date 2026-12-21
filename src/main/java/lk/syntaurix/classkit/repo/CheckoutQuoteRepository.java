package lk.syntaurix.classkit.repo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import lk.syntaurix.classkit.entity.CheckoutQuote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CheckoutQuoteRepository extends JpaRepository<CheckoutQuote, Long> {
    // Different request keys can still compete for the same single-use quote.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CheckoutQuote> findByQuoteTokenAndCustomerId(String quoteToken, Long customerId);
}
