package lk.syntaurix.classkit.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AdminDtos {

    private AdminDtos() {
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AdminDashboardDto {
        private long newOrders;
        private long awaitingPacking;
        private long awaitingCourierHandover;
        private long deliveryExceptions;
        private long pendingBooklistQuotes;
        private long lowStockSkus;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class OrderNoteRequest {
        @NotBlank
        private String note;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class OrderCancelRequest {
        @NotBlank(message = "Cancellation reason is required.")
        private String reason;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ParcelItemAllocation {
        @NotNull
        private Long orderItemId;
        @Min(1)
        private int quantity;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateParcelRequest {
        @Size(max = 100)
        private String courierName;
        @Size(max = 100)
        private String trackingReference;
        @NotEmpty
        private List<@NotNull @Valid ParcelItemAllocation> items;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateParcelStatusRequest {
        @NotBlank
        private String status;
        @Size(max = 100)
        private String courierName;
        @Size(max = 100)
        private String trackingReference;
        @Size(max = 300)
        private String summaryEn;
        @Size(max = 400)
        private String summarySi;
        @Size(max = 400)
        private String staffNote;
        @Size(max = 300)
        private String proofSummary;
        @Size(max = 300)
        private String failureReason;
        @Size(max = 300)
        private String nextAction;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class StockAdjustRequest {
        @NotNull
        private Long skuId;
        @NotBlank
        private String movementType; // RECEIPT, DAMAGE, ADJUSTMENT, RETURN_RESTOCK
        private int quantityDelta;
        @NotBlank(message = "Reason is required for stock adjustments.")
        private String reason;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class PaymentReconcileRequest {
        @NotBlank
        private String status; // COD_COLLECTED, PAID, FAILED, VOIDED
        private String providerReference;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RefundRequest {
        @NotNull
        private BigDecimal amountLkr;
        @NotBlank
        private String method;
        @NotBlank
        private String reason;
        private String inspectionNotes;
        private String reference;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CategoryUpsertRequest {
        @NotBlank
        private String slug;
        @NotBlank
        private String nameEn;
        @NotBlank
        private String nameSi;
        private String descriptionEn;
        private String descriptionSi;
        private String imageUrl;
        private int displayOrder = 0;
        private boolean active = true;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class BrandUpsertRequest {
        @NotBlank
        private String slug;
        @NotBlank
        private String name;
        private String country;
        private String logoUrl;
        private boolean active = true;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ProductUpsertRequest {
        @NotBlank
        private String slug;
        @NotNull
        private Long categoryId;
        @NotBlank
        private String titleEn;
        @NotBlank
        private String titleSi;
        private String descriptionEn;
        private String descriptionSi;
        private String specsEn;
        private String specsSi;
        private String primaryImageUrl;
        private List<String> galleryUrls;
        private boolean featured;
        private boolean published = true;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class SkuUpsertRequest {
        @NotNull
        private Long brandId;
        @NotBlank
        private String skuCode;
        @NotBlank
        private String variantLabel;
        @NotNull
        private BigDecimal priceLkr;
        private int initialPhysicalStock;
        private int lowStockThreshold = 5;
        private String barcode;
        private String imageUrl;
        private boolean active = true;
        private Map<String, String> options;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CmsUpsertRequest {
        @NotBlank
        private String contentKey;
        @NotBlank
        private String contentType;
        @NotBlank
        private String publishStatus;
        private String eyebrowEn;
        private String eyebrowSi;
        @NotBlank
        private String titleEn;
        @NotBlank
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

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class StaffCreateRequest {
        @NotBlank
        private String username;
        @NotBlank
        private String fullName;
        @NotBlank
        private String password;
        @NotEmpty
        private Set<String> roles;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class StaffRoleUpdateRequest {
        @NotEmpty
        private Set<String> roles;
        private boolean active = true;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AnalyticsDto {
        private long orderCount;
        private String collectedSalesLkr;
        private String refundsLkr;
        private String averageOrderValueLkr;
        private long returningCustomers;
        private long booklistsTotal;
        private long booklistsAccepted;
        private double averagePackHours;
        private double averageDeliveryHours;
        private List<TopProductRow> topProducts;
        private List<CourierStatRow> courierStats;
        private String methodologyNote;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TopProductRow {
        private String skuCode;
        private String title;
        private long unitsSold;
        private String revenueLkr;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CourierStatRow {
        private String courierName;
        private long parcelCount;
        private long deliveredCount;
        private long failedCount;
        private double failedRatePercent;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StockMovementDto {
        private Long id;
        private Long skuId;
        private String skuCode;
        private String movementType;
        private int quantityDelta;
        private int physicalAfter;
        private int reservedAfter;
        private String referenceType;
        private String referenceId;
        private String reason;
        private String actorName;
        private String createdAt;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AuditLogDto {
        private Long id;
        private String actorType;
        private String actorId;
        private String actorName;
        private String action;
        private String entityType;
        private String entityId;
        private String reason;
        private String changedFields;
        private String createdAt;
    }
}
