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
@Table(name = "order_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "item_type", nullable = false, length = 20)
    private String itemType; // SKU or KIT

    @Column(name = "sku_id")
    private Long skuId;

    @Column(name = "kit_id")
    private Long kitId;

    @Column(name = "sku_code", nullable = false, length = 80)
    private String skuCode;

    @Column(name = "product_title", nullable = false, length = 220)
    private String productTitle;

    @Column(name = "brand_name", length = 120)
    private String brandName;

    @Column(name = "variant_label", length = 220)
    private String variantLabel;

    @Column(name = "options_snapshot_json", length = 1000)
    private String optionsSnapshotJson;

    @Column(name = "kit_composition_json", length = 2500)
    private String kitCompositionJson;

    @Column(name = "unit_price_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceLkr;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_total_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotalLkr;

    @Column(name = "allocated_quantity", nullable = false)
    @Builder.Default
    private int allocatedQuantity = 0;

    @Column(name = "cancelled_quantity", nullable = false)
    @Builder.Default
    private int cancelledQuantity = 0;

    @Column(name = "returned_quantity", nullable = false)
    @Builder.Default
    private int returnedQuantity = 0;
}
