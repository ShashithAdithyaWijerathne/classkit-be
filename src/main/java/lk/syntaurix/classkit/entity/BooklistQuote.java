package lk.syntaurix.classkit.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "booklist_quotes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_booklist_quote_version", columnNames = {"booklist_request_id", "version_number"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BooklistQuote extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booklist_request_id", nullable = false)
    private BooklistRequest booklistRequest;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "staff_notes", length = 1000)
    private String staffNotes;

    @Column(name = "revision_request_note", length = 800)
    private String revisionRequestNote;

    @Column(name = "subtotal_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalLkr;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "superseded", nullable = false)
    @Builder.Default
    private boolean superseded = false;

    @Column(name = "accepted", nullable = false)
    @Builder.Default
    private boolean accepted = false;

    @Column(name = "substitutions_approved", nullable = false)
    @Builder.Default
    private boolean substitutionsApproved = false;

    @OneToMany(mappedBy = "quote", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<BooklistQuoteItem> items = new ArrayList<>();
}
