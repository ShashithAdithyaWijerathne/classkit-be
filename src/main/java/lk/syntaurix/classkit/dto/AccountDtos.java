package lk.syntaurix.classkit.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

public final class AccountDtos {

    private AccountDtos() {
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateProfileRequest {
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120)
        private String fullName;
        @Email(message = "Please enter a valid email address.")
        @Size(max = 160)
        private String email;
        @Pattern(regexp = "en|si", message = "Language must be English (en) or Sinhala (si).")
        private String preferredLanguage;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AddressRequest {
        @NotBlank(message = "Address label is required.")
        @Size(max = 60)
        private String label;
        @NotBlank(message = "Recipient name is required.")
        @Size(max = 120)
        private String recipientName;
        @NotBlank(message = "Contact mobile is required.")
        @Size(max = 20)
        private String contactMobile;
        @NotBlank(message = "Address line 1 is required.")
        @Size(max = 200)
        private String addressLine1;
        @Size(max = 200)
        private String addressLine2;
        @NotBlank(message = "City is required.")
        @Size(max = 80)
        private String city;
        @NotBlank(message = "District is required.")
        @Size(max = 80)
        private String district;
        @Size(max = 20)
        private String postalCode;
        @Size(max = 250)
        private String deliveryNotes;
        @JsonProperty("isDefault")
        private boolean isDefault;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AddressDto {
        private Long id;
        private String label;
        private String recipientName;
        private String contactMobile;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String district;
        private String postalCode;
        private String deliveryNotes;
        @JsonProperty("isDefault")
        private boolean isDefault;
    }

    public record CustomPackItem(@NotNull @Min(1) Long skuId, @Min(1) int quantity) {}

    public record CustomPackRequest(@NotEmpty List<@NotNull @Valid CustomPackItem> items) {}

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CartItemRequest {
        private String itemType = "SKU"; // SKU or KIT
        private Long skuId;
        private Long kitId;
        private Map<Long, Long> kitSelections; // kitItemId -> selected skuId
        @Min(1)
        private int quantity = 1;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateCartQtyRequest {
        @Min(0)
        private int quantity;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class MergeCartRequest {
        private List<CartItemRequest> items;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CartLineDto {
        private Long id;
        private String itemType;
        private Long skuId;
        private Long kitId;
        private String slug;
        private String skuCode;
        private String titleEn;
        private String titleSi;
        private String brandName;
        private String variantLabel;
        private String imageUrl;
        private String unitPriceLkr;
        private int quantity;
        private String lineTotalLkr;
        private int availableStock;
        private boolean inStock;
        private Map<Long, Long> kitSelections;
        private List<String> kitSummaryLines;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CartDto {
        private List<CartLineDto> items;
        private int totalQuantity;
        private String subtotalLkr;
        private String currency;
        private boolean hasUnavailableItems;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class NotificationDto {
        private Long id;
        private String eventType;
        private String titleEn;
        private String titleSi;
        private String messageEn;
        private String messageSi;
        private String linkUrl;
        private boolean read;
        private String createdAt;
    }
}
