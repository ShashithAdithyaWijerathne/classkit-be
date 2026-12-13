package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.NewsletterRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

public interface NewsletterRequestRepository extends JpaRepository<NewsletterRequest, String> {
    // Atomic MariaDB upsert keeps repeat/concurrent requests idempotent without
    // resetting the original consent timestamp or an existing subscription state.
    @Modifying
    @Query(value = "INSERT INTO newsletter_requests (email, requested_at, status) " +
            "VALUES (:email, :requestedAt, 'PENDING') ON DUPLICATE KEY UPDATE email = email", nativeQuery = true)
    int requestUpdates(@Param("email") String email, @Param("requestedAt") Instant requestedAt);
}
