package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "checkout_quotes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutQuote extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quote_token", nullable = false, unique = true, length = 64)
    private String quoteToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "source_type", nullable = false, length = 20)
    private String sourceType; // CART or BOOKLIST

    @Column(name = "booklist_quote_id")
    private Long booklistQuoteId;

    @Column(name = "delivery_zone_id", nullable = false)
    private Long deliveryZoneId;

    @Column(name = "subtotal_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalLkr;

    @Column(name = "shipping_fee_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingFeeLkr;

    @Column(name = "discount_lkr", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discountLkr = BigDecimal.ZERO;

    @Column(name = "total_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalLkr;

    @Lob
    @Column(name = "lines_snapshot_json", nullable = false, columnDefinition = "LONGTEXT")
    private String linesSnapshotJson;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed", nullable = false)
    @Builder.Default
    private boolean consumed = false;
}
