package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "delivery_zones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryZone extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name_en", nullable = false, length = 120)
    private String nameEn;

    @Column(name = "name_si", nullable = false, length = 160)
    private String nameSi;

    @Column(name = "districts_csv", nullable = false, length = 600)
    private String districtsCsv;

    @Column(name = "fee_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal feeLkr;

    @Column(name = "free_shipping_threshold_lkr", precision = 12, scale = 2)
    private BigDecimal freeShippingThresholdLkr;

    @Column(name = "estimated_days_min", nullable = false)
    @Builder.Default
    private int estimatedDaysMin = 1;

    @Column(name = "estimated_days_max", nullable = false)
    @Builder.Default
    private int estimatedDaysMax = 3;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
