package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.BooklistQuote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BooklistQuoteRepository extends JpaRepository<BooklistQuote, Long> {
    Optional<BooklistQuote> findByIdAndBooklistRequestId(Long id, Long booklistRequestId);
}
