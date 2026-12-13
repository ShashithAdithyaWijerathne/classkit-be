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

@Entity
@Table(name = "products")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", nullable = false, unique = true, length = 140)
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "title_en", nullable = false, length = 200)
    private String titleEn;

    @Column(name = "title_si", nullable = false, length = 240)
    private String titleSi;

    @Column(name = "description_en", length = 2000)
    private String descriptionEn;

    @Column(name = "description_si", length = 2400)
    private String descriptionSi;

    @Column(name = "specs_en", length = 1200)
    private String specsEn;

    @Column(name = "specs_si", length = 1400)
    private String specsSi;

    @Column(name = "primary_image_url", length = 400)
    private String primaryImageUrl;

    @Column(name = "gallery_urls_csv", length = 1600)
    private String galleryUrlsCsv;

    @Column(name = "featured", nullable = false)
    @Builder.Default
    private boolean featured = false;

    @Column(name = "published", nullable = false)
    @Builder.Default
    private boolean published = true;
}
