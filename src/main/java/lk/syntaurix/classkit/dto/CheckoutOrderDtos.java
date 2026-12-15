package lk.syntaurix.classkit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

public final class CheckoutOrderDtos {

    private CheckoutOrderDtos() {
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CheckoutQuoteRequest {
        private Long addressId;
        private String district;
        private Long booklistQuoteId;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CheckoutQuoteLineDto {
        private String itemType;
        private Long skuId;
        private Long kitId;
        private Map<Long, Integer> componentsPerKit;
        private String skuCode;
        private String title;
        private String brandName;
        private String variantLabel;
        private int quantity;
        private String unitPriceLkr;
        private String lineTotalLkr;
        private boolean available;
        private String availabilityNote;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CheckoutQuoteDto {
        private String quoteToken;
        private String sourceType;
        private Long booklistQuoteId;
        private String deliveryZoneNameEn;
        private String deliveryZoneNameSi;
        private String subtotalLkr;
        private String shippingFeeLkr;
        private String discountLkr;
        private String totalLkr;
        private String currency;
        private String expiresAt;
        private List<String> enabledPaymentMethods;
        private boolean allItemsAvailable;
        private List<CheckoutQuoteLineDto> lines;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CheckoutOrderRequest {
        @NotBlank(message = "Quote token is required.")
        private String quoteToken;
        @NotBlank(message = "Payment method is required.")
        private String paymentMethod;
        private Long addressId;
        private AccountDtos.AddressRequest address;
        private String deliveryNotes;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OrderItemDto {
        private Long id;
        private String itemType;
        private Long skuId;
        private Long kitId;
        private String skuCode;
        private String productTitle;
        private String brandName;
        private String variantLabel;
        private String optionsSnapshotJson;
        private String kitCompositionJson;
        private String unitPriceLkr;
        private int quantity;
        private String lineTotalLkr;
        private int allocatedQuantity;
        private int cancelledQuantity;
        private int returnedQuantity;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OrderPaymentDto {
        private Long id;
        private String method;
        private String status;
        private String amountLkr;
        private String providerReference;
        private String collectedBy;
        private String collectedAt;
        private String notes;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OrderRefundDto {
        private Long id;
        private String status;
        private String method;
        private String amountLkr;
        private String reason;
        private String inspectionNotes;
        private String reference;
        private String processedBy;
        private String processedAt;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ParcelItemDto {
        private Long id;
        private Long orderItemId;
        private String skuCode;
        private String productTitle;
        private String brandName;
        private String variantLabel;
        private int quantity;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TrackingEventDto {
        private Long id;
        private String status;
        private String eventTime;
        private String receivedAt;
        private String source;
        private String summaryEn;
        private String summarySi;
        private String staffNote;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ParcelDto {
        private Long id;
        private String parcelNumber;
        private String orderNumber;
        private String status;
        private String courierName;
        private String trackingReference;
        private String packedBy;
        private String packedAt;
        private String handedOverAt;
        private String deliveredAt;
        private String proofSummary;
        private String failureReason;
        private String nextAction;
        private List<ParcelItemDto> items;
        private List<TrackingEventDto> events;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OrderSummaryDto {
        private Long id;
        private String orderNumber;
        private String status;
        private String paymentStatus;
        private String paymentMethod;
        private String totalLkr;
        private String currency;
        private String placedAt;
        private String estimatedDeliveryDate;
        private int itemCount;
        private int parcelCount;
        private String customerName;
        private String customerMobile;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class OrderDetailDto {
        private Long id;
        private String orderNumber;
        private Long customerId;
        private String customerName;
        private String customerMobile;
        private String status;
        private String paymentStatus;
        private String paymentMethod;
        private String currency;
        private String subtotalLkr;
        private String shippingFeeLkr;
        private String discountLkr;
        private String totalLkr;
        private String deliveryRecipientName;
        private String deliveryContactMobile;
        private String deliveryAddressLine1;
        private String deliveryAddressLine2;
        private String deliveryCity;
        private String deliveryDistrict;
        private String deliveryPostalCode;
        private String deliveryZoneName;
        private String deliveryNotes;
        private String estimatedDeliveryDate;
        private String placedAt;
        private String confirmedAt;
        private String cancelledAt;
        private String cancellationReason;
        private Long sourceBooklistId;
        private String staffInternalNotes;
        private List<OrderItemDto> items;
        private List<OrderPaymentDto> payments;
        private List<OrderRefundDto> refunds;
        private List<ParcelDto> parcels;
        private boolean cancellable;
        private boolean returnEligible;
    }
}
