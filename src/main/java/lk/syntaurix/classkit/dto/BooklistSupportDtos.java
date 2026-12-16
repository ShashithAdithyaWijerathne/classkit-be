package lk.syntaurix.classkit.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

public final class BooklistSupportDtos {

    private BooklistSupportDtos() {
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class BooklistQuoteItemInput {
        @NotNull
        private Long skuId;
        @NotBlank
        private String requestedItemText;
        @Min(1)
        private int quantity;
        private boolean substitute;
        private String substituteReason;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class BooklistQuoteCreateRequest {
        private String staffNotes;
        @Min(1)
        private int validDays = 7;
        @NotEmpty
        private List<BooklistQuoteItemInput> items;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class BooklistRevisionRequest {
        @NotBlank(message = "Please tell us what you would like revised.")
        private String note;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class BooklistAcceptRequest {
        @NotNull
        private Long quoteId;
        private boolean approveSubstitutions;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BooklistAttachmentDto {
        private Long id;
        private String originalFilename;
        private String contentType;
        private long sizeBytes;
        private String downloadUrl;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BooklistQuoteItemDto {
        private Long id;
        private Long skuId;
        private String skuCode;
        private String productTitle;
        private String brandName;
        private String variantLabel;
        private String requestedItemText;
        private int quantity;
        private String unitPriceLkr;
        private String lineTotalLkr;
        private boolean substitute;
        private String substituteReason;
        private int availableStock;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BooklistQuoteDto {
        private Long id;
        private int versionNumber;
        private String staffNotes;
        private String revisionRequestNote;
        private String subtotalLkr;
        private String expiresAt;
        private boolean expired;
        private boolean superseded;
        private boolean accepted;
        private boolean substitutionsApproved;
        private boolean hasSubstitutions;
        private String createdAt;
        private List<BooklistQuoteItemDto> items;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BooklistRequestDto {
        private Long id;
        private String requestNumber;
        private Long customerId;
        private String customerName;
        private String customerMobile;
        private String gradeLabel;
        private String schoolName;
        private String customerNotes;
        private String status;
        private String convertedOrderNumber;
        private String createdAt;
        private List<BooklistAttachmentDto> attachments;
        private List<BooklistQuoteDto> quotes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class SupportCaseCreateRequest {
        private String orderNumber;
        @NotBlank(message = "Subject is required.")
        private String subject;
        private String caseType = "GENERAL"; // GENERAL, CANCELLATION, RETURN
        @NotBlank(message = "Message is required.")
        private String message;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class SupportMessageRequest {
        @NotBlank(message = "Message body is required.")
        private String body;
        private boolean internalNote = false;
        private String newStatus;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SupportMessageDto {
        private Long id;
        private String senderType;
        private String senderName;
        private String body;
        private boolean internalNote;
        private String createdAt;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SupportCaseDto {
        private Long id;
        private String caseNumber;
        private Long customerId;
        private String customerName;
        private String customerMobile;
        private String orderNumber;
        private String subject;
        private String caseType;
        private String status;
        private String createdAt;
        private List<SupportMessageDto> messages;
    }
}
