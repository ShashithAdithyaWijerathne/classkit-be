package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.syntaurix.classkit.dto.AdminDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.BooklistSupportDtos;
import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.service.AdminService;
import lk.syntaurix.classkit.service.BooklistSupportService;
import lk.syntaurix.classkit.service.ImageUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Operations", description = "Staff workspace endpoints for orders, parcels, stock, catalogue, booklists, analytics, and settings")
public class AdminController {

    private final AdminService adminService;
    private final BooklistSupportService booklistSupportService;
    private final ImageUploadService imageUploadService;
    private final lk.syntaurix.classkit.repo.ContactInquiryRepository contactInquiryRepository;
    private final lk.syntaurix.classkit.repo.NewsletterSubscriberRepository newsletterSubscriberRepository;

    @GetMapping("/dashboard")
    @Operation(summary = "Get actionable dashboard queue counts")
    public StandardResponse<AdminDtos.AdminDashboardDto> getDashboard() {
        return StandardResponse.ok("Dashboard retrieved.", adminService.getDashboard());
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','SUPPORT')")
    @Operation(summary = "List and filter orders")
    public StandardResponse<List<CheckoutOrderDtos.OrderSummaryDto>> listOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listOrders(status, paymentStatus, q, from, to, page, size);
        return StandardResponse.ok("Orders retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/orders/{orderNumber}")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','SUPPORT')")
    @Operation(summary = "Get order detail for staff")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> getOrder(@PathVariable String orderNumber) {
        return StandardResponse.ok("Order retrieved.", adminService.getOrder(orderNumber));
    }

    @PostMapping("/orders/{orderNumber}/confirm")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "Confirm a newly placed order")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> confirmOrder(
            @PathVariable String orderNumber, @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Order confirmed.", adminService.confirmOrder(orderNumber, staff));
    }

    @PostMapping("/orders/{orderNumber}/notes")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','SUPPORT')")
    @Operation(summary = "Add internal staff note to an order")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> addOrderNote(
            @PathVariable String orderNumber,
            @Valid @RequestBody AdminDtos.OrderNoteRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Note added.", adminService.addOrderNote(orderNumber, req.getNote(), staff));
    }

    @PostMapping("/orders/{orderNumber}/cancel")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "Cancel an eligible pre-dispatch order")
    public StandardResponse<CheckoutOrderDtos.OrderDetailDto> cancelOrder(
            @PathVariable String orderNumber,
            @Valid @RequestBody AdminDtos.OrderCancelRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Order cancelled.", adminService.cancelOrder(orderNumber, req.getReason(), staff));
    }

    @GetMapping("/parcels")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','SUPPORT')")
    @Operation(summary = "List and filter parcels")
    public StandardResponse<List<CheckoutOrderDtos.ParcelDto>> listParcels(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listParcels(status, q, page, size);
        return StandardResponse.ok("Parcels retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/parcels/{parcelId}")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','SUPPORT')")
    @Operation(summary = "Get parcel detail")
    public StandardResponse<CheckoutOrderDtos.ParcelDto> getParcel(@PathVariable Long parcelId) {
        return StandardResponse.ok("Parcel retrieved.", adminService.getParcel(parcelId));
    }

    @PostMapping("/orders/{orderNumber}/parcels")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "Create a parcel with allocated order item quantities")
    public ResponseEntity<StandardResponse<CheckoutOrderDtos.ParcelDto>> createParcel(
            @PathVariable String orderNumber,
            @Valid @RequestBody AdminDtos.CreateParcelRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Parcel created.", adminService.createParcel(orderNumber, req, staff)));
    }

    @PostMapping("/parcels/{parcelId}/status")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "Update parcel status and record tracking event")
    public StandardResponse<CheckoutOrderDtos.ParcelDto> updateParcelStatus(
            @PathVariable Long parcelId,
            @RequestHeader(value = "X-Request-ID", required = false) String requestId,
            @Valid @RequestBody AdminDtos.UpdateParcelStatusRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Parcel status updated.", adminService.updateParcelStatus(parcelId, requestId, req, staff));
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "Search customers")
    public StandardResponse<List<AuthDtos.CustomerProfileDto>> listCustomers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listCustomers(q, page, size);
        return StandardResponse.ok("Customers retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/customers/{customerId}")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "Get customer profile")
    public StandardResponse<AuthDtos.CustomerProfileDto> getCustomer(@PathVariable Long customerId) {
        return StandardResponse.ok("Customer retrieved.", adminService.getCustomer(customerId));
    }

    @PostMapping(value = "/uploads/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Upload a category or product image (Cloudinary or configured storage)")
    public ResponseEntity<StandardResponse<ImageUploadService.UploadResult>> uploadImage(
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Image uploaded successfully.", imageUploadService.uploadImage(file)));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Create a catalogue category")
    public ResponseEntity<StandardResponse<CatalogDtos.CategoryDto>> createCategory(
            @Valid @RequestBody AdminDtos.CategoryUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Category created.", adminService.createCategory(req, staff)));
    }

    @PatchMapping("/categories/{categoryId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Update a catalogue category")
    public StandardResponse<CatalogDtos.CategoryDto> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody AdminDtos.CategoryUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Category updated.", adminService.updateCategory(categoryId, req, staff));
    }

    @DeleteMapping("/categories/{categoryId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Deactivate a catalogue category")
    public StandardResponse<Void> deleteCategory(
            @PathVariable Long categoryId,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        adminService.deleteCategory(categoryId, staff);
        return StandardResponse.ok("Category deactivated.", null);
    }

    @PostMapping("/brands")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Create a brand")
    public ResponseEntity<StandardResponse<CatalogDtos.BrandDto>> createBrand(
            @Valid @RequestBody AdminDtos.BrandUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Brand created.", adminService.createBrand(req, staff)));
    }

    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE','FULFILMENT')")
    @Operation(summary = "List products for admin")
    public StandardResponse<List<CatalogDtos.ProductSummaryDto>> listProducts(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listProducts(q, page, size);
        return StandardResponse.ok("Products retrieved.", res.items(), res.pagination());
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Create a product")
    public ResponseEntity<StandardResponse<CatalogDtos.ProductDetailDto>> createProduct(
            @Valid @RequestBody AdminDtos.ProductUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Product created.", adminService.createProduct(req, staff)));
    }

    @PatchMapping("/products/{productId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Update a product")
    public StandardResponse<CatalogDtos.ProductDetailDto> updateProduct(
            @PathVariable Long productId,
            @Valid @RequestBody AdminDtos.ProductUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Product updated.", adminService.updateProduct(productId, req, staff));
    }

    @DeleteMapping("/products/{productId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Unpublish a product")
    public StandardResponse<Void> deleteProduct(
            @PathVariable Long productId,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        adminService.deleteProduct(productId, staff);
        return StandardResponse.ok("Product unpublished.", null);
    }

    @PostMapping("/products/{productId}/skus")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Create a variant SKU for a product")
    public ResponseEntity<StandardResponse<CatalogDtos.ProductSkuDto>> createSku(
            @PathVariable Long productId,
            @Valid @RequestBody AdminDtos.SkuUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("SKU created.", adminService.createSku(productId, req, staff)));
    }

    @PatchMapping("/skus/{skuId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Update SKU price, barcode, or active status")
    public StandardResponse<CatalogDtos.ProductSkuDto> updateSku(
            @PathVariable Long skuId,
            @Valid @RequestBody AdminDtos.SkuUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("SKU updated.", adminService.updateSku(skuId, req, staff));
    }

    @GetMapping("/stock")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE','FULFILMENT')")
    @Operation(summary = "List SKU stock balances")
    public StandardResponse<List<CatalogDtos.ProductSkuDto>> listStock(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listStock(q, lowStockOnly, page, size);
        return StandardResponse.ok("Stock retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/stock/movements")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE','FULFILMENT')")
    @Operation(summary = "List stock movement audit")
    public StandardResponse<List<AdminDtos.StockMovementDto>> listMovements(
            @RequestParam(required = false) Long skuId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listStockMovements(skuId, page, size);
        return StandardResponse.ok("Stock movements retrieved.", res.items(), res.pagination());
    }

    @PostMapping("/stock/adjust")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT','CATALOGUE')")
    @Operation(summary = "Adjust SKU physical stock with reason")
    public StandardResponse<CatalogDtos.ProductSkuDto> adjustStock(
            @RequestHeader(value = "X-Request-ID", required = false) String requestId,
            @Valid @RequestBody AdminDtos.StockAdjustRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Stock adjusted.", adminService.adjustStock(requestId, req, staff));
    }

    @GetMapping("/booklists")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "List booklist requests")
    public StandardResponse<List<BooklistSupportDtos.BooklistRequestDto>> listBooklists(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = booklistSupportService.listAdminBooklists(status, q, page, size);
        return StandardResponse.ok("Booklists retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/booklists/{id}")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "Get booklist request detail")
    public StandardResponse<BooklistSupportDtos.BooklistRequestDto> getBooklist(@PathVariable Long id) {
        return StandardResponse.ok("Booklist retrieved.", booklistSupportService.getAdminBooklist(id));
    }

    @PostMapping("/booklists/{id}/quote")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "Issue a new versioned booklist quote")
    public StandardResponse<BooklistSupportDtos.BooklistRequestDto> issueQuote(
            @PathVariable Long id,
            @Valid @RequestBody BooklistSupportDtos.BooklistQuoteCreateRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Quote issued.", booklistSupportService.issueQuote(id, staff.displayName(), req));
    }

    @GetMapping("/booklists/attachments/{attachmentId}")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','FULFILMENT')")
    @Operation(summary = "Download customer booklist attachment")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long attachmentId) {
        var dl = booklistSupportService.downloadAttachment(attachmentId, null, true);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.filename() + "\"")
                .body(dl.resource());
    }

    @GetMapping("/support")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "List support cases")
    public StandardResponse<List<BooklistSupportDtos.SupportCaseDto>> listSupport(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = booklistSupportService.listAdminSupportCases(status, page, size);
        return StandardResponse.ok("Support cases retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/support/{caseId}")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "Get support case detail including internal notes")
    public StandardResponse<BooklistSupportDtos.SupportCaseDto> getSupport(@PathVariable Long caseId) {
        return StandardResponse.ok("Support case retrieved.", booklistSupportService.getAdminSupportCase(caseId));
    }

    @PostMapping("/support/{caseId}/messages")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "Reply to support case or add internal note")
    public StandardResponse<BooklistSupportDtos.SupportCaseDto> replySupport(
            @PathVariable Long caseId,
            @Valid @RequestBody BooklistSupportDtos.SupportMessageRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Message recorded.",
                booklistSupportService.replyAdminSupportCase(caseId, staff.displayName(), req));
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "List payment records")
    public StandardResponse<List<CheckoutOrderDtos.OrderPaymentDto>> listPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listPayments(page, size);
        return StandardResponse.ok("Payments retrieved.", res.items(), res.pagination());
    }

    @PostMapping("/payments/{paymentId}/reconcile")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "Reconcile COD collection or payment status")
    public StandardResponse<CheckoutOrderDtos.OrderPaymentDto> reconcilePayment(
            @PathVariable Long paymentId,
            @Valid @RequestBody AdminDtos.PaymentReconcileRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("Payment reconciled.", adminService.reconcilePayment(paymentId, req, staff));
    }

    @GetMapping("/refunds")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "List refunds")
    public StandardResponse<List<CheckoutOrderDtos.OrderRefundDto>> listRefunds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var res = adminService.listRefunds(page, size);
        return StandardResponse.ok("Refunds retrieved.", res.items(), res.pagination());
    }

    @PostMapping("/orders/{orderNumber}/refunds")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Process an order refund")
    public ResponseEntity<StandardResponse<CheckoutOrderDtos.OrderRefundDto>> createRefund(
            @PathVariable String orderNumber,
            @RequestHeader(value = "X-Request-ID", required = false) String requestId,
            @Valid @RequestBody AdminDtos.RefundRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Refund processed.", adminService.createRefund(orderNumber, requestId, req, staff)));
    }

    @GetMapping("/content")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "List all CMS content including drafts")
    public StandardResponse<List<CatalogDtos.CmsContentDto>> listCms() {
        return StandardResponse.ok("CMS content retrieved.", adminService.listAllCms());
    }

    @PostMapping("/content")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Create or update CMS content")
    public StandardResponse<CatalogDtos.CmsContentDto> upsertCms(
            @Valid @RequestBody AdminDtos.CmsUpsertRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        return StandardResponse.ok("CMS content saved.", adminService.upsertCms(req, staff));
    }

    @DeleteMapping("/content/{contentId}")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE')")
    @Operation(summary = "Delete CMS content")
    public StandardResponse<Void> deleteCms(
            @PathVariable Long contentId,
            @AuthenticationPrincipal AuthenticatedPrincipal staff) {
        adminService.deleteCms(contentId, staff);
        return StandardResponse.ok("CMS content deleted.", null);
    }

    @GetMapping("/settings/delivery-zones")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "List delivery zones")
    public StandardResponse<List<CatalogDtos.DeliveryZoneDto>> listDeliveryZones() {
        return StandardResponse.ok("Delivery zones retrieved.", adminService.listAllDeliveryZones());
    }

    @GetMapping("/settings/couriers")
    @PreAuthorize("hasAnyRole('OWNER','FULFILMENT')")
    @Operation(summary = "List courier partners")
    public StandardResponse<List<CatalogDtos.CourierPartnerDto>> listCouriers() {
        return StandardResponse.ok("Couriers retrieved.", adminService.listAllCouriers());
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE','FULFILMENT')")
    @Operation(summary = "Get store analytics for date range")
    public StandardResponse<AdminDtos.AnalyticsDto> getAnalytics(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return StandardResponse.ok("Analytics retrieved.", adminService.getAnalytics(from, to));
    }

    @GetMapping("/analytics/export")
    @PreAuthorize("hasAnyRole('OWNER','CATALOGUE','FULFILMENT')")
    @Operation(summary = "Export analytics summary as CSV")
    public ResponseEntity<byte[]> exportAnalytics(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        String csv = adminService.exportAnalyticsCsv(from, to);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"classkit-analytics.csv\"")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "List staff accounts")
    public StandardResponse<List<AuthDtos.StaffProfileDto>> listStaff() {
        return StandardResponse.ok("Staff retrieved.", adminService.listStaff());
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Create a staff account")
    public ResponseEntity<StandardResponse<AuthDtos.StaffProfileDto>> createStaff(
            @Valid @RequestBody AdminDtos.StaffCreateRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Staff created.", adminService.createStaff(req, actor)));
    }

    @PatchMapping("/staff/{staffId}")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Update staff roles and active status")
    public StandardResponse<AuthDtos.StaffProfileDto> updateStaff(
            @PathVariable Long staffId,
            @Valid @RequestBody AdminDtos.StaffRoleUpdateRequest req,
            @AuthenticationPrincipal AuthenticatedPrincipal actor) {
        return StandardResponse.ok("Staff updated.", adminService.updateStaffRoles(staffId, req, actor));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "List audit trail")
    public StandardResponse<List<AdminDtos.AuditLogDto>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        var res = adminService.listAuditLogs(page, size);
        return StandardResponse.ok("Audit logs retrieved.", res.items(), res.pagination());
    }

    @GetMapping("/contact-inquiries")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "List customer contact inquiries")
    public StandardResponse<List<lk.syntaurix.classkit.entity.ContactInquiry>> listContactInquiries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        var p = contactInquiryRepository.findAllByOrderByCreatedAtDesc(
                org.springframework.data.domain.PageRequest.of(page, size));
        return StandardResponse.ok("Contact inquiries retrieved.", p.getContent());
    }

    @PatchMapping("/contact-inquiries/{id}")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT')")
    @Operation(summary = "Update contact inquiry status or reply")
    public StandardResponse<lk.syntaurix.classkit.entity.ContactInquiry> updateContactInquiry(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, String> body) {
        var inq = contactInquiryRepository.findById(id)
                .orElseThrow(() -> lk.syntaurix.classkit.exceptions.ApiException.notFound("INQUIRY_NOT_FOUND", "Inquiry not found."));
        if (body.containsKey("status") && body.get("status") != null && !body.get("status").isBlank()) {
            inq.setStatus(body.get("status").trim().toUpperCase());
        }
        if (body.containsKey("adminReply")) {
            inq.setAdminReply(body.get("adminReply"));
        }
        return StandardResponse.ok("Inquiry updated.", contactInquiryRepository.save(inq));
    }

    @GetMapping("/newsletter")
    @PreAuthorize("hasAnyRole('OWNER','SUPPORT','CATALOGUE')")
    @Operation(summary = "List newsletter subscribers")
    public StandardResponse<List<lk.syntaurix.classkit.entity.NewsletterSubscriber>> listNewsletter(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        var request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var p = newsletterSubscriberRepository.findAll(request);
        var pagination = new StandardResponse.PaginationMeta(
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        return StandardResponse.ok("Newsletter subscribers retrieved.", p.getContent(), pagination);
    }
}
