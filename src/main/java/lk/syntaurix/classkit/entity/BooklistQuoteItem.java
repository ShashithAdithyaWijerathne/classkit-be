package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "booklist_quote_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BooklistQuoteItem extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quote_id", nullable = false)
    private BooklistQuote quote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sku_id", nullable = false)
    private ProductSku sku;

    @Column(name = "requested_item_text", nullable = false, length = 220)
    private String requestedItemText;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_price_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceLkr;

    @Column(name = "line_total_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotalLkr;

    @Column(name = "substitute", nullable = false)
    @Builder.Default
    private boolean substitute = false;

    @Column(name = "substitute_reason", length = 300)
    private String substituteReason;
}
