package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

/** Requests are not active subscriptions until a future email-confirmation flow. */
@Entity
@Table(name = "newsletter_requests")
@Getter
@Setter
@NoArgsConstructor
public class NewsletterRequest {
    @Id
    @Column(length = 160)
    private String email;
    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;
    @Column(nullable = false, length = 20)
    private String status = "PENDING";
}
