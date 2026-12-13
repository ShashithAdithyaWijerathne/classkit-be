package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.CheckoutQuote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CheckoutQuoteRepository extends JpaRepository<CheckoutQuote, Long> {
    Optional<CheckoutQuote> findByQuoteTokenAndCustomerId(String quoteToken, Long customerId);
}
