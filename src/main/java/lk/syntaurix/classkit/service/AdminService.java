package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.AdminDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;

import java.time.LocalDate;
import java.util.List;

public interface AdminService {
    AdminDtos.AdminDashboardDto getDashboard();

    OrderPageResult listOrders(String status, String paymentStatus, String q, LocalDate from, LocalDate to, int page, int size);
    CheckoutOrderDtos.OrderDetailDto getOrder(String orderNumber);
    CheckoutOrderDtos.OrderDetailDto confirmOrder(String orderNumber, AuthenticatedPrincipal staff);
    CheckoutOrderDtos.OrderDetailDto addOrderNote(String orderNumber, String note, AuthenticatedPrincipal staff);
    CheckoutOrderDtos.OrderDetailDto cancelOrder(String orderNumber, String reason, AuthenticatedPrincipal staff);

    ParcelPageResult listParcels(String status, String q, int page, int size);
    CheckoutOrderDtos.ParcelDto getParcel(Long parcelId);
    CheckoutOrderDtos.ParcelDto createParcel(String orderNumber, AdminDtos.CreateParcelRequest request, AuthenticatedPrincipal staff);
    CheckoutOrderDtos.ParcelDto updateParcelStatus(Long parcelId, String requestId, AdminDtos.UpdateParcelStatusRequest request, AuthenticatedPrincipal staff);

    CustomerPageResult listCustomers(String q, int page, int size);
    AuthDtos.CustomerProfileDto getCustomer(Long customerId);

    CatalogDtos.CategoryDto createCategory(AdminDtos.CategoryUpsertRequest request, AuthenticatedPrincipal staff);
    CatalogDtos.CategoryDto updateCategory(Long categoryId, AdminDtos.CategoryUpsertRequest request, AuthenticatedPrincipal staff);
    void deleteCategory(Long categoryId, AuthenticatedPrincipal staff);
    CatalogDtos.BrandDto createBrand(AdminDtos.BrandUpsertRequest request, AuthenticatedPrincipal staff);
    ProductPageResult listProducts(String q, int page, int size);
    CatalogDtos.ProductDetailDto createProduct(AdminDtos.ProductUpsertRequest request, AuthenticatedPrincipal staff);
    CatalogDtos.ProductDetailDto updateProduct(Long productId, AdminDtos.ProductUpsertRequest request, AuthenticatedPrincipal staff);
    void deleteProduct(Long productId, AuthenticatedPrincipal staff);
    CatalogDtos.ProductSkuDto createSku(Long productId, AdminDtos.SkuUpsertRequest request, AuthenticatedPrincipal staff);
    CatalogDtos.ProductSkuDto updateSku(Long skuId, AdminDtos.SkuUpsertRequest request, AuthenticatedPrincipal staff);

    StockPageResult listStock(String q, boolean lowStockOnly, int page, int size);
    MovementPageResult listStockMovements(Long skuId, int page, int size);
    CatalogDtos.ProductSkuDto adjustStock(String requestId, AdminDtos.StockAdjustRequest request, AuthenticatedPrincipal staff);

    PaymentPageResult listPayments(int page, int size);
    CheckoutOrderDtos.OrderPaymentDto reconcilePayment(Long paymentId, AdminDtos.PaymentReconcileRequest request, AuthenticatedPrincipal staff);
    RefundPageResult listRefunds(int page, int size);
    CheckoutOrderDtos.OrderRefundDto createRefund(String orderNumber, String requestId, AdminDtos.RefundRequest request, AuthenticatedPrincipal staff);

    List<CatalogDtos.CmsContentDto> listAllCms();
    CatalogDtos.CmsContentDto upsertCms(AdminDtos.CmsUpsertRequest request, AuthenticatedPrincipal staff);
    void deleteCms(Long contentId, AuthenticatedPrincipal staff);

    List<CatalogDtos.DeliveryZoneDto> listAllDeliveryZones();
    List<CatalogDtos.CourierPartnerDto> listAllCouriers();

    AdminDtos.AnalyticsDto getAnalytics(LocalDate from, LocalDate to);
    String exportAnalyticsCsv(LocalDate from, LocalDate to);

    List<AuthDtos.StaffProfileDto> listStaff();
    AuthDtos.StaffProfileDto createStaff(AdminDtos.StaffCreateRequest request, AuthenticatedPrincipal actor);
    AuthDtos.StaffProfileDto updateStaffRoles(Long staffId, AdminDtos.StaffRoleUpdateRequest request, AuthenticatedPrincipal actor);
    AuditPageResult listAuditLogs(int page, int size);

    record OrderPageResult(List<CheckoutOrderDtos.OrderSummaryDto> items, StandardResponse.PaginationMeta pagination) {}
    record ParcelPageResult(List<CheckoutOrderDtos.ParcelDto> items, StandardResponse.PaginationMeta pagination) {}
    record CustomerPageResult(List<AuthDtos.CustomerProfileDto> items, StandardResponse.PaginationMeta pagination) {}
    record ProductPageResult(List<CatalogDtos.ProductSummaryDto> items, StandardResponse.PaginationMeta pagination) {}
    record StockPageResult(List<CatalogDtos.ProductSkuDto> items, StandardResponse.PaginationMeta pagination) {}
    record MovementPageResult(List<AdminDtos.StockMovementDto> items, StandardResponse.PaginationMeta pagination) {}
    record PaymentPageResult(List<CheckoutOrderDtos.OrderPaymentDto> items, StandardResponse.PaginationMeta pagination) {}
    record RefundPageResult(List<CheckoutOrderDtos.OrderRefundDto> items, StandardResponse.PaginationMeta pagination) {}
    record AuditPageResult(List<AdminDtos.AuditLogDto> items, StandardResponse.PaginationMeta pagination) {}
}
