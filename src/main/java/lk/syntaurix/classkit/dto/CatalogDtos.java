package lk.syntaurix.classkit.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CategoryDto {
        private Long id;
        private String slug;
        private String nameEn;
        private String nameSi;
        private String descriptionEn;
        private String descriptionSi;
        private String imageUrl;
        private int displayOrder;
        private boolean active;
        private List<AttributeDefinitionDto> attributes;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BrandDto {
        private Long id;
        private String slug;
        private String name;
        private String country;
        private String logoUrl;
        private boolean active;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AttributeDefinitionDto {
        private Long id;
        private String code;
        private String labelEn;
        private String labelSi;
        private String valueType;
        private String unit;
        private List<String> allowedChoices;
        private int displayOrder;
        private boolean requiredForVariant;
        private boolean filterable;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProductSummaryDto {
        private Long id;
        private String slug;
        private String categorySlug;
        private String categoryNameEn;
        private String categoryNameSi;
        private String titleEn;
        private String titleSi;
        private String primaryImageUrl;
        private String minPriceLkr;
        private String maxPriceLkr;
        private boolean inStock;
        private boolean featured;
        private boolean published;
        private List<String> brandNames;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProductSkuDto {
        private Long id;
        private String skuCode;
        private Long brandId;
        private String brandSlug;
        private String brandName;
        private String variantLabel;
        private String priceLkr;
        private int availableStock;
        private int physicalStock;
        private int reservedStock;
        private int lowStockThreshold;
        private boolean inStock;
        private String barcode;
        private String imageUrl;
        private boolean active;
        private Map<String, String> options;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProductDetailDto {
        private Long id;
        private String slug;
        private CategoryDto category;
        private String titleEn;
        private String titleSi;
        private String descriptionEn;
        private String descriptionSi;
        private String specsEn;
        private String specsSi;
        private String primaryImageUrl;
        private List<String> galleryUrls;
        private boolean featured;
        private boolean published;
        private List<BrandDto> brands;
        private List<AttributeDefinitionDto> optionOrder;
        private List<ProductSkuDto> skus;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class KitAlternativeDto {
        private Long id;
        private Long skuId;
        private String skuCode;
        private String variantLabel;
        private String optionLabelEn;
        private String optionLabelSi;
        private int availableStock;
        private boolean active;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class KitItemDto {
        private Long id;
        private Long defaultSkuId;
        private String defaultSkuCode;
        private String defaultVariantLabel;
        private String slotLabelEn;
        private String slotLabelSi;
        private int quantity;
        private int defaultAvailableStock;
        private boolean configurable;
        private List<KitAlternativeDto> alternatives;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class KitDto {
        private Long id;
        private String slug;
        private String gradeCode;
        private String titleEn;
        private String titleSi;
        private String descriptionEn;
        private String descriptionSi;
        private String priceLkr;
        private String imageUrl;
        private int displayOrder;
        private boolean published;
        private int availableStock;
        private boolean inStock;
        private List<KitItemDto> items;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CmsContentDto {
        private Long id;
        private String contentKey;
        private String contentType;
        private String publishStatus;
        private String eyebrowEn;
        private String eyebrowSi;
        private String titleEn;
        private String titleSi;
        private String bodyEn;
        private String bodySi;
        private String ctaLabelEn;
        private String ctaLabelSi;
        private String ctaHref;
        private String secondaryCtaLabelEn;
        private String secondaryCtaLabelSi;
        private String secondaryCtaHref;
        private String imageUrl;
        private int displayOrder;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DeliveryZoneDto {
        private Long id;
        private String code;
        private String nameEn;
        private String nameSi;
        private List<String> districts;
        private String feeLkr;
        private String freeShippingThresholdLkr;
        private int estimatedDaysMin;
        private int estimatedDaysMax;
        private boolean active;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CourierPartnerDto {
        private Long id;
        private String code;
        private String name;
        private boolean supportsCod;
        private boolean supportsLabelPrint;
        private String trackingUrlTemplate;
        private boolean active;
    }
}
