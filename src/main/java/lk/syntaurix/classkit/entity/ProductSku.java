package lk.syntaurix.classkit.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(name = "product_skus", uniqueConstraints = {
        @UniqueConstraint(name = "uk_sku_code", columnNames = "sku_code"),
        @UniqueConstraint(name = "uk_product_combination", columnNames = {"product_id", "combination_key"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSku extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Column(name = "sku_code", nullable = false, length = 80)
    private String skuCode;

    @Column(name = "combination_key", nullable = false, length = 400)
    private String combinationKey;

    @Column(name = "variant_label", nullable = false, length = 220)
    private String variantLabel;

    @Column(name = "price_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceLkr;

    @Column(name = "physical_stock", nullable = false)
    @Builder.Default
    private int physicalStock = 0;

    @Column(name = "reserved_stock", nullable = false)
    @Builder.Default
    private int reservedStock = 0;

    @Column(name = "low_stock_threshold", nullable = false)
    @Builder.Default
    private int lowStockThreshold = 5;

    @Column(name = "barcode", length = 80)
    private String barcode;

    @Column(name = "image_url", length = 400)
    private String imageUrl;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_sku_options", joinColumns = @JoinColumn(name = "sku_id"))
    @MapKeyColumn(name = "option_key", length = 60)
    @Column(name = "option_value", nullable = false, length = 120)
    @Builder.Default
    private Map<String, String> options = new LinkedHashMap<>();

    public int getAvailableStock() {
        return Math.max(0, physicalStock - reservedStock);
    }
}
