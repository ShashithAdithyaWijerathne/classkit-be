package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lk.syntaurix.classkit.enums.CmsContentType;
import lk.syntaurix.classkit.enums.ContentPublishStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cms_contents")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CmsContent extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_key", nullable = false, unique = true, length = 80)
    private String contentKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 30)
    private CmsContentType contentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "publish_status", nullable = false, length = 20)
    @Builder.Default
    private ContentPublishStatus publishStatus = ContentPublishStatus.PUBLISHED;

    @Column(name = "eyebrow_en", length = 120)
    private String eyebrowEn;

    @Column(name = "eyebrow_si", length = 160)
    private String eyebrowSi;

    @Column(name = "title_en", nullable = false, length = 240)
    private String titleEn;

    @Column(name = "title_si", nullable = false, length = 280)
    private String titleSi;

    @Column(name = "body_en", length = 2000)
    private String bodyEn;

    @Column(name = "body_si", length = 2400)
    private String bodySi;

    @Column(name = "cta_label_en", length = 100)
    private String ctaLabelEn;

    @Column(name = "cta_label_si", length = 140)
    private String ctaLabelSi;

    @Column(name = "cta_href", length = 250)
    private String ctaHref;

    @Column(name = "secondary_cta_label_en", length = 100)
    private String secondaryCtaLabelEn;

    @Column(name = "secondary_cta_label_si", length = 140)
    private String secondaryCtaLabelSi;

    @Column(name = "secondary_cta_href", length = 250)
    private String secondaryCtaHref;

    @Column(name = "image_url", length = 400)
    private String imageUrl;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 0;
}
