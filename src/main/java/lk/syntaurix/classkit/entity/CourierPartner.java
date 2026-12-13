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

@Entity
@Table(name = "courier_partners")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourierPartner extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "supports_cod", nullable = false)
    @Builder.Default
    private boolean supportsCod = true;

    @Column(name = "supports_label_print", nullable = false)
    @Builder.Default
    private boolean supportsLabelPrint = false;

    @Column(name = "tracking_url_template", length = 300)
    private String trackingUrlTemplate;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
