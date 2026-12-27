package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.dto.AdminDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.BooklistSupportDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.service.AccountService;
import lk.syntaurix.classkit.service.BooklistSupportService;
import lk.syntaurix.classkit.service.CheckoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Customer Account", description = "Customer profile, addresses, cart, orders, booklists, notifications, and support")
public class CustomerAccountController {

    private final AccountService accountService;
    private final CheckoutOrderService orderService;
    private final BooklistSupportService booklistSupportService;

    @GetMapping("/profile")
    @Operation(summary = "Get current customer profile")
    public StandardResponse<AuthDtos.CustomerProfileDto> getProfile(@AuthenticationPrincipal AuthenticatedPrincipal p) {
        return StandardResponse.ok("Profile retrieved.", accountService.getProfile(p.id()));
    }

    @PatchMapping("/profile")
    @Operation(summary = "Update customer profile and language preference")
    public StandardResponse<AuthDtos.CustomerProfileDto> updateProfile(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @Valid @RequestBody AccountDtos.UpdateProfileRequest req) {
        return StandardResponse.ok("Profile updated.", accountService.updateProfile(p.id(), req));
    }

    @GetMapping("/addresses")
    @Operation(summary = "List saved delivery addresses")
    public StandardResponse<List<AccountDtos.AddressDto>> listAddresses(@AuthenticationPrincipal AuthenticatedPrincipal p) {
        return StandardResponse.ok("Addresses retrieved.", accountService.listAddresses(p.id()));
    }

    @PostMapping("/addresses")
    @Operation(summary = "Create a delivery address")
    public ResponseEntity<StandardResponse<AccountDtos.AddressDto>> createAddress(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @Valid @RequestBody AccountDtos.AddressRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Address saved.", accountService.createAddress(p.id(), req)));
    }

    @PatchMapping("/addresses/{id}")
    @Operation(summary = "Update a delivery address")
    public StandardResponse<AccountDtos.AddressDto> updateAddress(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable Long id,
            @Valid @RequestBody AccountDtos.AddressRequest req) {
        return StandardResponse.ok("Address updated.", accountService.updateAddress(p.id(), id, req));
    }

    @DeleteMapping("/addresses/{id}")
    @Operation(summary = "Delete a delivery address")
    public StandardResponse<Void> deleteAddress(@AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long id) {
        accountService.deleteAddress(p.id(), id);
        return StandardResponse.ok("Address deleted.", null);
    }

    @PostMapping("/addresses/{id}/default")
    @Operation(summary = "Set default delivery address")
    public StandardResponse<AccountDtos.AddressDto> setDefaultAddress(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long id) {
        return StandardResponse.ok("Default address updated.", accountService.setDefaultAddress(p.id(), id));
    }

    @GetMapping("/cart")
    @Operation(summary = "Get customer cart")
    public StandardResponse<AccountDtos.CartDto> getCart(@AuthenticationPrincipal AuthenticatedPrincipal p) {
        return StandardResponse.ok("Cart retrieved.", accountService.getCart(p.id()));
    }

    @PostMapping("/cart/items")
    @Operation(summary = "Add SKU or school kit to cart")
    public StandardResponse<AccountDtos.CartDto> addCartItem(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @Valid @RequestBody AccountDtos.CartItemRequest req) {
        return StandardResponse.ok("Item added to cart.", accountService.addCartItem(p.id(), req));
    }

    @PostMapping("/cart/custom-pack")
    @Operation(summary = "Add all custom pack products in one transaction")
    public StandardResponse<AccountDtos.CartDto> addCustomPack(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @Valid @RequestBody AccountDtos.CustomPackRequest req) {
        return StandardResponse.ok("Pack added to cart.", accountService.addCustomPack(p.id(), req));
    }

    @PatchMapping("/cart/items/{itemId}")
    @Operation(summary = "Update cart item quantity")
    public StandardResponse<AccountDtos.CartDto> updateCartItem(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable Long itemId,
            @Valid @RequestBody AccountDtos.UpdateCartQtyRequest req) {
        return StandardResponse.ok("Cart updated.", accountService.updateCartItemQuantity(p.id(), itemId, req.getQuantity()));
    }

    @DeleteMapping("/cart/items/{itemId}")
    @Operation(summary = "Remove cart item")
    public StandardResponse<AccountDtos.CartDto> removeCartItem(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long itemId) {
        return StandardResponse.ok("Item removed from cart.", accountService.removeCartItem(p.id(), itemId));
    }

    @PostMapping("/cart/merge")
    @Operation(summary = "Merge anonymous guest cart into authenticated cart")
    public StandardResponse<AccountDtos.CartDto> mergeCart(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestBody AccountDtos.MergeCartRequest req) {
        return StandardResponse.ok("Cart merged.", accountService.mergeGuestCart(p.id(), req));
    }

    @GetMapping("/orders")
    @Operation(summary = "List customer orders")
    public StandardResponse<List<CheckoutOrderDtos.OrderSummaryDto>> listOrders(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = orderService.listCustomerOrders(p.id(), page, size);
        return StandardResponse.ok("Orders retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/orders/{orderNumber}")
    @Operation(summary = "Get customer order detail with snapshots, payments, and parcels")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> getOrder(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable String orderNumber) {
        return StandardResponse.ok("Order retrieved.", orderService.getCustomerOrder(p.id(), orderNumber));
    }

    @PostMapping("/orders/{orderNumber}/cancel")
    @Operation(summary = "Cancel eligible pre-dispatch order")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> cancelOrder(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable String orderNumber,
            @Valid @RequestBody AdminDtos.OrderCancelRequest req) {
        return StandardResponse.ok("Order cancelled.", orderService.cancelCustomerOrder(p.id(), orderNumber, req.getReason()));
    }

    @PostMapping(value = "/booklists", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Submit a custom booklist request with optional photo or PDF")
    public ResponseEntity<StandardResponse<BooklistSupportDtos.BooklistRequestDto>> submitBooklist(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestParam String gradeLabel,
            @RequestParam(required = false) String schoolName,
            @RequestParam(required = false) String customerNotes,
            @RequestParam(required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Booklist submitted.",
                        booklistSupportService.submitBooklist(p.id(), gradeLabel, schoolName, customerNotes, file)));
    }

    @GetMapping("/booklists")
    @Operation(summary = "List customer booklist requests")
    public StandardResponse<List<BooklistSupportDtos.BooklistRequestDto>> listBooklists(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = booklistSupportService.listCustomerBooklists(p.id(), page, size);
        return StandardResponse.ok("Booklists retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/booklists/{id}")
    @Operation(summary = "Get booklist request and quote versions")
    public StandardResponse<BooklistSupportDtos.BooklistRequestDto> getBooklist(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long id) {
        return StandardResponse.ok("Booklist retrieved.", booklistSupportService.getCustomerBooklist(p.id(), id));
    }

    @PostMapping("/booklists/{id}/revise")
    @Operation(summary = "Request a revision on a quoted booklist")
    public StandardResponse<BooklistSupportDtos.BooklistRequestDto> requestRevision(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable Long id,
            @Valid @RequestBody BooklistSupportDtos.BooklistRevisionRequest req) {
        return StandardResponse.ok("Revision requested.", booklistSupportService.requestRevision(p.id(), id, req.getNote()));
    }

    @PostMapping("/booklists/{id}/accept")
    @Operation(summary = "Accept the active booklist quote version")
    public StandardResponse<BooklistSupportDtos.BooklistRequestDto> acceptBooklistQuote(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable Long id,
            @RequestHeader("X-Request-ID") String requestId,
            @Valid @RequestBody BooklistSupportDtos.BooklistAcceptRequest req) {
        return StandardResponse.ok("Quote accepted.", booklistSupportService.acceptQuote(p.id(), id, requestId, req));
    }

    @GetMapping("/booklists/attachments/{attachmentId}")
    @Operation(summary = "Download owned booklist attachment")
    public ResponseEntity<Resource> downloadAttachment(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long attachmentId) {
        var dl = booklistSupportService.downloadAttachment(attachmentId, p.id(), false);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.filename() + "\"")
                .body(dl.resource());
    }

    @GetMapping("/notifications")
    @Operation(summary = "List customer account notifications")
    public StandardResponse<List<AccountDtos.NotificationDto>> listNotifications(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = accountService.listNotifications(p.id(), page, size);
        return StandardResponse.ok("Notifications retrieved.", res.items(), res.pagination());
    }

    @PostMapping("/notifications/{id}/read")
    @Operation(summary = "Mark notification as read")
    public StandardResponse<Void> markNotificationRead(
            @AuthenticationPrincipal AuthenticatedPrincipal p, @PathVariable Long id) {
        accountService.markNotificationRead(p.id(), id);
        return StandardResponse.ok("Notification marked as read.", null);
    }

    @GetMapping("/support")
    @Operation(summary = "List customer support cases")
    public StandardResponse<List<BooklistSupportDtos.SupportCaseDto>> listSupport(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestParam(required = false) String orderNumber) {
        return StandardResponse.ok("Support cases retrieved.", booklistSupportService.listCustomerSupportCases(p.id(), orderNumber));
    }

    @PostMapping("/support")
    @Operation(summary = "Create a support, cancellation, or return case")
    public ResponseEntity<StandardResponse<BooklistSupportDtos.SupportCaseDto>> createSupport(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @Valid @RequestBody BooklistSupportDtos.SupportCaseCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Support case created.", booklistSupportService.createCustomerSupportCase(p.id(), req)));
    }

    @PostMapping("/support/{caseId}/messages")
    @Operation(summary = "Reply to an owned support case")
    public StandardResponse<BooklistSupportDtos.SupportCaseDto> replySupport(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @PathVariable Long caseId,
            @Valid @RequestBody BooklistSupportDtos.SupportMessageRequest req) {
        return StandardResponse.ok("Reply sent.", booklistSupportService.replyCustomerSupportCase(p.id(), caseId, req.getBody()));
    }
}
