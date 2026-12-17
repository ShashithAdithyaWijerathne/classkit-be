package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.dto.AdminDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.CmsContent;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.entity.OrderPayment;
import lk.syntaurix.classkit.entity.OrderRefund;
import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.entity.ParcelItem;
import lk.syntaurix.classkit.entity.Product;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.entity.StaffUser;
import lk.syntaurix.classkit.entity.StockMovement;
import lk.syntaurix.classkit.entity.TrackingEvent;
import lk.syntaurix.classkit.enums.BooklistStatus;
import lk.syntaurix.classkit.enums.CmsContentType;
import lk.syntaurix.classkit.enums.ContentPublishStatus;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.enums.ParcelStatus;
import lk.syntaurix.classkit.enums.PaymentMethod;
import lk.syntaurix.classkit.enums.PaymentStatus;
import lk.syntaurix.classkit.enums.RefundStatus;
import lk.syntaurix.classkit.enums.StaffRole;
import lk.syntaurix.classkit.enums.StockMovementType;
import lk.syntaurix.classkit.enums.TrackingEventSource;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.AuditLogRepository;
import lk.syntaurix.classkit.repo.BooklistRequestRepository;
import lk.syntaurix.classkit.repo.BrandRepository;
import lk.syntaurix.classkit.repo.CategoryRepository;
import lk.syntaurix.classkit.repo.CmsContentRepository;
import lk.syntaurix.classkit.repo.CourierPartnerRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.DeliveryZoneRepository;
import lk.syntaurix.classkit.repo.OrderPaymentRepository;
import lk.syntaurix.classkit.repo.OrderRefundRepository;
import lk.syntaurix.classkit.repo.OrderRepository;
import lk.syntaurix.classkit.repo.ParcelRepository;
import lk.syntaurix.classkit.repo.ProductRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.StaffUserRepository;
import lk.syntaurix.classkit.repo.StockMovementRepository;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.service.AdminService;
import lk.syntaurix.classkit.service.AuditService;
import lk.syntaurix.classkit.service.IdempotencyService;
import lk.syntaurix.classkit.service.NotificationService;
import lk.syntaurix.classkit.util.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final OrderRepository orderRepository;
    private final ParcelRepository parcelRepository;
    private final BooklistRequestRepository booklistRequestRepository;
    private final ProductSkuRepository skuRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final StockMovementRepository stockMovementRepository;
    private final OrderPaymentRepository paymentRepository;
    private final OrderRefundRepository refundRepository;
    private final CustomerRepository customerRepository;
    private final CmsContentRepository cmsContentRepository;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final CourierPartnerRepository courierPartnerRepository;
    private final StaffUserRepository staffUserRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final CheckoutOrderServiceImpl orderService;
    private final CatalogServiceImpl catalogService;
    private final AuditService auditService;
    private final IdempotencyService idempotencyService;
    private final NotificationService notificationService;
    private final ClassKitMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardDto getDashboard() {
        return AdminDtos.AdminDashboardDto.builder()
                .newOrders(orderRepository.countByStatus(OrderStatus.PLACED))
                .awaitingPacking(orderRepository.countByStatus(OrderStatus.CONFIRMED)
                        + orderRepository.countByStatus(OrderStatus.PACKING))
                .awaitingCourierHandover(parcelRepository.countByStatusIn(List.of(ParcelStatus.PACKED)))
                .deliveryExceptions(parcelRepository.countByStatusIn(List.of(
                        ParcelStatus.DELIVERY_FAILED, ParcelStatus.DELAYED, ParcelStatus.RETURN_IN_PROGRESS)))
                .pendingBooklistQuotes(booklistRequestRepository.countByStatusIn(List.of(
                        BooklistStatus.SUBMITTED, BooklistStatus.REVISION_REQUESTED)))
                .lowStockSkus(skuRepository.countLowStockSkus())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderPageResult listOrders(String status, String paymentStatus, String q, LocalDate from, LocalDate to, int page, int size) {
        OrderStatus st = parseEnum(OrderStatus.class, status);
        PaymentStatus pst = parseEnum(PaymentStatus.class, paymentStatus);
        Instant fromInst = from != null ? from.atStartOfDay(TimeUtil.COLOMBO).toInstant() : null;
        Instant toInst = to != null ? to.plusDays(1).atStartOfDay(TimeUtil.COLOMBO).toInstant().minusNanos(1) : null;
        String cleanQ = clean(q);

        Page<Order> res = orderRepository.searchAdmin(
                st, pst, cleanQ, fromInst, toInst,
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(Sort.Direction.DESC, "placedAt"))
        );
        return new OrderPageResult(
                res.getContent().stream().map(orderService::toOrderSummaryDto).toList(),
                meta(res)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutOrderDtos.OrderDetailDto getOrder(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        return orderService.toOrderDetailDto(order, true);
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderDetailDto confirmOrder(String orderNumber, AuthenticatedPrincipal staff) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (order.getStatus() != OrderStatus.PLACED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only newly placed orders can be confirmed.");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(Instant.now());
        Order saved = orderRepository.save(order);

        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "ORDER_CONFIRMED", "ORDER", orderNumber, "Staff confirmed order", "status: PLACED -> CONFIRMED");
        notificationService.notifyCustomer(order.getCustomer(), "ORDER_CONFIRMED",
                "Order " + orderNumber + " confirmed",
                orderNumber + " ඇණවුම තහවුරු කරන ලදී",
                "Your order has been confirmed and queued for packing.",
                "ඔබගේ ඇණවුම තහවුරු කර ඇත.",
                "/account/orders/" + orderNumber);

        return orderService.toOrderDetailDto(saved, true);
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderDetailDto addOrderNote(String orderNumber, String note, AuthenticatedPrincipal staff) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        String existing = order.getStaffInternalNotes() == null ? "" : order.getStaffInternalNotes() + "\n";
        order.setStaffInternalNotes(existing + "[" + TimeUtil.formatColombo(Instant.now()) + " " + staff.displayName() + "] " + note.trim());
        return orderService.toOrderDetailDto(orderRepository.save(order), true);
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderDetailDto cancelOrder(String orderNumber, String reason, AuthenticatedPrincipal staff) {
        Order order = orderRepository.findLockedByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Cannot cancel a delivered or already cancelled order.");
        }
        boolean anyDispatched = order.getParcels().stream().anyMatch(Parcel::isStockDeducted);
        if (anyDispatched) {
            throw ApiException.conflict("ALREADY_DISPATCHED",
                    "One or more parcels were already handed to courier. Process a return/refund instead.");
        }

        orderService.releaseReservedStockForOrder(order, staff.displayName(), "Staff cancelled: " + reason);
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order.setCancellationReason(reason.trim());
        if (order.getPaymentStatus() == PaymentStatus.COD_PENDING || order.getPaymentStatus() == PaymentStatus.PENDING) {
            order.setPaymentStatus(PaymentStatus.VOIDED);
        }
        Order saved = orderRepository.save(order);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "ORDER_CANCELLED", "ORDER", orderNumber, reason, "status -> CANCELLED");
        return orderService.toOrderDetailDto(saved, true);
    }

    @Override
    @Transactional(readOnly = true)
    public ParcelPageResult listParcels(String status, String q, int page, int size) {
        ParcelStatus st = parseEnum(ParcelStatus.class, status);
        Page<Parcel> res = parcelRepository.searchAdmin(
                st, clean(q),
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(Sort.Direction.DESC, "id"))
        );
        return new ParcelPageResult(
                res.getContent().stream().map(p -> orderService.toParcelDto(p, true)).toList(),
                meta(res)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutOrderDtos.ParcelDto getParcel(Long parcelId) {
        Parcel p = parcelRepository.findById(parcelId)
                .orElseThrow(() -> ApiException.notFound("PARCEL_NOT_FOUND", "Parcel not found."));
        return orderService.toParcelDto(p, true);
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.ParcelDto createParcel(String orderNumber, AdminDtos.CreateParcelRequest request, AuthenticatedPrincipal staff) {
        Order order = orderRepository.findLockedByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.conflict("ORDER_CANCELLED", "Cannot create parcels for a cancelled order.");
        }

        String parcelNumber = orderNumber + "-P" + (order.getParcels().size() + 1);
        Parcel parcel = Parcel.builder()
                .parcelNumber(parcelNumber)
                .order(order)
                .status(ParcelStatus.PACKING)
                .courierName(clean(request.getCourierName()))
                .trackingReference(clean(request.getTrackingReference()))
                .packedBy(staff.displayName())
                .build();

        Map<Long, OrderItem> itemMap = order.getItems().stream()
                .collect(Collectors.toMap(OrderItem::getId, i -> i));

        for (AdminDtos.ParcelItemAllocation alloc : request.getItems()) {
            OrderItem oi = itemMap.get(alloc.getOrderItemId());
            if (oi == null) {
                throw ApiException.badRequest("INVALID_ORDER_ITEM", "Order item does not belong to this order.");
            }
            int remaining = oi.getQuantity() - oi.getCancelledQuantity() - oi.getAllocatedQuantity();
            if (alloc.getQuantity() > remaining) {
                throw ApiException.conflict("OVER_ALLOCATION",
                        "Cannot allocate " + alloc.getQuantity() + " of " + oi.getSkuCode() + " (only " + remaining + " unallocated).");
            }
            oi.setAllocatedQuantity(oi.getAllocatedQuantity() + alloc.getQuantity());
            parcel.getItems().add(ParcelItem.builder()
                    .parcel(parcel)
                    .orderItem(oi)
                    .quantity(alloc.getQuantity())
                    .build());
        }

        Instant now = Instant.now();
        parcel.getEvents().add(TrackingEvent.builder()
                .parcel(parcel)
                .status(ParcelStatus.PACKING)
                .eventTime(now)
                .receivedAt(now)
                .source(TrackingEventSource.STAFF)
                .summaryEn("Packing started for parcel " + parcelNumber + ".")
                .summarySi(parcelNumber + " පාර්සලය ඇසුරුම් කිරීම ආරම්භ කරන ලදී.")
                .staffNote("Created by " + staff.displayName())
                .build());

        order.getParcels().add(parcel);
        recomputeOrderStatus(order);
        Order savedOrder = orderRepository.save(order);
        Parcel savedParcel = savedOrder.getParcels().stream()
                .filter(p -> p.getParcelNumber().equals(parcelNumber))
                .findFirst().orElse(parcel);

        return orderService.toParcelDto(savedParcel, true);
    }

    @Override
    // The idempotency lookup precedes the order lock. Read parcel state after any lock wait.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckoutOrderDtos.ParcelDto updateParcelStatus(Long parcelId, String requestId,
                                                          AdminDtos.UpdateParcelStatusRequest request, AuthenticatedPrincipal staff) {
        return idempotencyService.executeIdempotent(
                "STAFF:" + staff.id(),
                "PARCEL_STATUS:" + parcelId,
                requestId,
                request,
                200,
                CheckoutOrderDtos.ParcelDto.class,
                () -> doUpdateParcelStatus(parcelId, request, staff)
        );
    }

    Order lockActiveParcelOrder(Long parcelId) {
        Order order = orderRepository.findLockedByParcelId(parcelId)
                .orElseThrow(() -> ApiException.notFound("PARCEL_NOT_FOUND", "Parcel not found."));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.conflict("ORDER_CANCELLED", "Cannot update parcels for a cancelled order.");
        }
        return order;
    }

    private CheckoutOrderDtos.ParcelDto doUpdateParcelStatus(Long parcelId, AdminDtos.UpdateParcelStatusRequest request, AuthenticatedPrincipal staff) {
        // Serialize dispatch with cancellation and allocation before loading parcel state.
        Order order = lockActiveParcelOrder(parcelId);
        Parcel parcel = order.getParcels().stream()
                .filter(candidate -> parcelId.equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("PARCEL_NOT_FOUND", "Parcel not found."));
        ParcelStatus nextStatus = parseEnum(ParcelStatus.class, request.getStatus());
        if (nextStatus == null) {
            throw ApiException.badRequest("INVALID_PARCEL_STATUS", "Unsupported parcel status.");
        }

        Instant now = Instant.now();
        if (clean(request.getCourierName()) != null) {
            parcel.setCourierName(request.getCourierName().trim());
        }
        if (clean(request.getTrackingReference()) != null) {
            parcel.setTrackingReference(request.getTrackingReference().trim());
        }

        if (nextStatus == ParcelStatus.PACKED) {
            parcel.setPackedAt(now);
            parcel.setPackedBy(staff.displayName());
        } else if (nextStatus == ParcelStatus.HANDED_TO_COURIER) {
            parcel.setHandedOverAt(now);
            if (!parcel.isStockDeducted()) {
                deductPhysicalStockForParcel(parcel, staff.displayName());
                parcel.setStockDeducted(true);
            }
        } else if (nextStatus == ParcelStatus.DELIVERED) {
            if (!parcel.isStockDeducted()) {
                deductPhysicalStockForParcel(parcel, staff.displayName());
                parcel.setStockDeducted(true);
            }
            parcel.setDeliveredAt(now);
            parcel.setProofSummary(clean(request.getProofSummary()) != null ? request.getProofSummary().trim() : "Delivered to recipient");
        } else if (nextStatus == ParcelStatus.DELIVERY_FAILED || nextStatus == ParcelStatus.DELAYED || nextStatus == ParcelStatus.RETURN_IN_PROGRESS) {
            parcel.setFailureReason(clean(request.getFailureReason()));
            parcel.setNextAction(clean(request.getNextAction()));
        }

        parcel.setStatus(nextStatus);
        String summaryEn = clean(request.getSummaryEn()) != null ? request.getSummaryEn().trim() : defaultSummaryEn(parcel, nextStatus);
        String summarySi = clean(request.getSummarySi()) != null ? request.getSummarySi().trim() : defaultSummarySi(parcel, nextStatus);

        parcel.getEvents().add(TrackingEvent.builder()
                .parcel(parcel)
                .status(nextStatus)
                .eventTime(now)
                .receivedAt(now)
                .source(TrackingEventSource.STAFF)
                .summaryEn(summaryEn)
                .summarySi(summarySi)
                .staffNote(clean(request.getStaffNote()))
                .build());

        recomputeOrderStatus(order);
        orderRepository.save(order);

        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "PARCEL_STATUS_UPDATED", "PARCEL", parcel.getParcelNumber(),
                clean(request.getStaffNote()), "status -> " + nextStatus.name());

        if (nextStatus == ParcelStatus.HANDED_TO_COURIER || nextStatus == ParcelStatus.DELIVERED || nextStatus == ParcelStatus.DELIVERY_FAILED) {
            notificationService.notifyCustomer(order.getCustomer(), "PARCEL_" + nextStatus.name(),
                    "Parcel " + parcel.getParcelNumber() + ": " + nextStatus.name().replace('_', ' '),
                    parcel.getParcelNumber() + " පාර්සල් යාවත්කාලීනය",
                    summaryEn, summarySi,
                    "/account/orders/" + order.getOrderNumber());
        }

        return orderService.toParcelDto(parcel, true);
    }

    private void deductPhysicalStockForParcel(Parcel parcel, String actorName) {
        Map<Long, Integer> deductMap = ParcelStock.quantities(objectMapper, parcel.getItems());
        List<Long> sortedIds = new ArrayList<>(new TreeSet<>(deductMap.keySet()));
        List<ProductSku> locked = skuRepository.findAllByIdInForUpdate(sortedIds);
        if (locked.size() != sortedIds.size()) throw ParcelStock.conflict();
        for (ProductSku sku : locked) {
            int qty = deductMap.get(sku.getId());
            if (sku.getPhysicalStock() < qty || sku.getReservedStock() < qty) throw ParcelStock.conflict();
            int newPhys = sku.getPhysicalStock() - qty;
            int newRes = sku.getReservedStock() - qty;
            sku.setPhysicalStock(newPhys);
            sku.setReservedStock(newRes);
            skuRepository.save(sku);
            stockMovementRepository.save(StockMovement.builder()
                    .sku(sku)
                    .movementType(StockMovementType.DISPATCH_DEDUCTION)
                    .quantityDelta(-qty)
                    .physicalAfter(newPhys)
                    .reservedAfter(newRes)
                    .referenceType("PARCEL")
                    .referenceId(parcel.getParcelNumber())
                    .reason("Dispatched in parcel " + parcel.getParcelNumber())
                    .actorName(actorName)
                    .build());
        }
    }

    private void recomputeOrderStatus(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) return;
        List<Parcel> parcels = order.getParcels();
        if (parcels.isEmpty()) return;

        boolean allItemsAllocated = order.getItems().stream()
                .allMatch(i -> i.getAllocatedQuantity() >= (i.getQuantity() - i.getCancelledQuantity()));
        long deliveredCount = parcels.stream().filter(p -> p.getStatus() == ParcelStatus.DELIVERED).count();
        long dispatchedCount = parcels.stream().filter(p ->
                p.getStatus() == ParcelStatus.HANDED_TO_COURIER
                        || p.getStatus() == ParcelStatus.IN_TRANSIT
                        || p.getStatus() == ParcelStatus.OUT_FOR_DELIVERY
                        || p.getStatus() == ParcelStatus.DELIVERED).count();
        long packedCount = parcels.stream().filter(p -> p.getStatus() == ParcelStatus.PACKED).count();

        if (allItemsAllocated && deliveredCount == parcels.size()) {
            order.setStatus(OrderStatus.DELIVERED);
        } else if (deliveredCount > 0) {
            order.setStatus(OrderStatus.PARTIALLY_DELIVERED);
        } else if (allItemsAllocated && dispatchedCount == parcels.size()) {
            order.setStatus(OrderStatus.DISPATCHED);
        } else if (dispatchedCount > 0) {
            order.setStatus(OrderStatus.PARTIALLY_DISPATCHED);
        } else if (allItemsAllocated && packedCount == parcels.size()) {
            order.setStatus(OrderStatus.PACKED);
        } else {
            order.setStatus(OrderStatus.PACKING);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerPageResult listCustomers(String q, int page, int size) {
        Page<Customer> res = customerRepository.search(clean(q), PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new CustomerPageResult(res.getContent().stream().map(mapper::toCustomerProfile).toList(), meta(res));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.CustomerProfileDto getCustomer(Long customerId) {
        return mapper.toCustomerProfile(customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found.")));
    }

    @Override
    @Transactional
    public CatalogDtos.CategoryDto createCategory(AdminDtos.CategoryUpsertRequest request, AuthenticatedPrincipal staff) {
        String slug = request.getSlug().trim().toLowerCase();
        if (categoryRepository.findBySlug(slug).isPresent()) {
            throw ApiException.conflict("DUPLICATE_CATEGORY", "Category slug already exists.");
        }
        Category saved = categoryRepository.save(Category.builder()
                .slug(slug)
                .nameEn(request.getNameEn().trim())
                .nameSi(request.getNameSi().trim())
                .descriptionEn(request.getDescriptionEn())
                .descriptionSi(request.getDescriptionSi())
                .imageUrl(request.getImageUrl())
                .displayOrder(request.getDisplayOrder())
                .active(request.isActive())
                .build());
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "CATEGORY_CREATED", "CATEGORY", saved.getSlug(), "Created category", saved.getNameEn());
        return mapper.toCategoryDto(saved);
    }

    @Override
    @Transactional
    public CatalogDtos.CategoryDto updateCategory(Long categoryId, AdminDtos.CategoryUpsertRequest request, AuthenticatedPrincipal staff) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("CATEGORY_NOT_FOUND", "Category not found."));
        cat.setSlug(request.getSlug().trim().toLowerCase());
        cat.setNameEn(request.getNameEn().trim());
        cat.setNameSi(request.getNameSi().trim());
        cat.setDescriptionEn(request.getDescriptionEn());
        cat.setDescriptionSi(request.getDescriptionSi());
        cat.setImageUrl(request.getImageUrl());
        cat.setDisplayOrder(request.getDisplayOrder());
        cat.setActive(request.isActive());
        Category saved = categoryRepository.save(cat);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "CATEGORY_UPDATED", "CATEGORY", saved.getSlug(), "Updated category", saved.getNameEn());
        return mapper.toCategoryDto(saved);
    }

    @Override
    @Transactional
    public void deleteCategory(Long categoryId, AuthenticatedPrincipal staff) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("CATEGORY_NOT_FOUND", "Category not found."));
        cat.setActive(false);
        categoryRepository.save(cat);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "CATEGORY_DEACTIVATED", "CATEGORY", cat.getSlug(), "Deactivated category", cat.getNameEn());
    }

    @Override
    @Transactional
    public CatalogDtos.BrandDto createBrand(AdminDtos.BrandUpsertRequest request, AuthenticatedPrincipal staff) {
        String slug = request.getSlug().trim().toLowerCase();
        if (brandRepository.findBySlug(slug).isPresent()) {
            throw ApiException.conflict("DUPLICATE_BRAND", "Brand slug already exists.");
        }
        Brand saved = brandRepository.save(Brand.builder()
                .slug(slug)
                .name(request.getName().trim())
                .country(request.getCountry())
                .logoUrl(request.getLogoUrl())
                .active(request.isActive())
                .build());
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "BRAND_CREATED", "BRAND", saved.getSlug(), "Created brand", saved.getName());
        return mapper.toBrandDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPageResult listProducts(String q, int page, int size) {
        Page<Product> res = productRepository.searchAll(clean(q), PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        List<CatalogDtos.ProductSummaryDto> items = res.getContent().stream()
                .map(p -> {
                    List<ProductSku> skus = skuRepository.findByProductIdOrderByIdAsc(p.getId());
                    BigDecimal min = skus.stream().map(ProductSku::getPriceLkr).min(BigDecimal::compareTo).orElse(null);
                    BigDecimal max = skus.stream().map(ProductSku::getPriceLkr).max(BigDecimal::compareTo).orElse(null);
                    boolean inStock = skus.stream().anyMatch(s -> s.isActive() && s.getAvailableStock() > 0);
                    return CatalogDtos.ProductSummaryDto.builder()
                            .id(p.getId())
                            .slug(p.getSlug())
                            .categorySlug(p.getCategory().getSlug())
                            .categoryNameEn(p.getCategory().getNameEn())
                            .categoryNameSi(p.getCategory().getNameSi())
                            .titleEn(p.getTitleEn())
                            .titleSi(p.getTitleSi())
                            .primaryImageUrl(p.getPrimaryImageUrl())
                            .minPriceLkr(mapper.money(min))
                            .maxPriceLkr(mapper.money(max))
                            .inStock(inStock)
                            .featured(p.isFeatured())
                            .published(p.isPublished())
                            .brandNames(skus.stream().map(s -> s.getBrand().getName()).distinct().toList())
                            .build();
                })
                .toList();
        return new ProductPageResult(items, meta(res));
    }

    @Override
    @Transactional
    public CatalogDtos.ProductDetailDto createProduct(AdminDtos.ProductUpsertRequest request, AuthenticatedPrincipal staff) {
        Category cat = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> ApiException.notFound("CATEGORY_NOT_FOUND", "Category not found."));
        Product product = Product.builder()
                .slug(request.getSlug().trim().toLowerCase())
                .category(cat)
                .titleEn(request.getTitleEn().trim())
                .titleSi(request.getTitleSi().trim())
                .descriptionEn(request.getDescriptionEn())
                .descriptionSi(request.getDescriptionSi())
                .specsEn(request.getSpecsEn())
                .specsSi(request.getSpecsSi())
                .primaryImageUrl(request.getPrimaryImageUrl())
                .galleryUrlsCsv(request.getGalleryUrls() != null ? String.join(",", request.getGalleryUrls()) : null)
                .featured(request.isFeatured())
                .published(request.isPublished())
                .build();
        Product saved = productRepository.save(product);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "PRODUCT_CREATED", "PRODUCT", String.valueOf(saved.getId()), "Created product", saved.getSlug());
        return catalogService.getProductBySlug(saved.getSlug());
    }

    @Override
    @Transactional
    public CatalogDtos.ProductDetailDto updateProduct(Long productId, AdminDtos.ProductUpsertRequest request, AuthenticatedPrincipal staff) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Product not found."));
        Category cat = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> ApiException.notFound("CATEGORY_NOT_FOUND", "Category not found."));
        product.setSlug(request.getSlug().trim().toLowerCase());
        product.setCategory(cat);
        product.setTitleEn(request.getTitleEn().trim());
        product.setTitleSi(request.getTitleSi().trim());
        product.setDescriptionEn(request.getDescriptionEn());
        product.setDescriptionSi(request.getDescriptionSi());
        product.setSpecsEn(request.getSpecsEn());
        product.setSpecsSi(request.getSpecsSi());
        product.setPrimaryImageUrl(request.getPrimaryImageUrl());
        product.setGalleryUrlsCsv(request.getGalleryUrls() != null ? String.join(",", request.getGalleryUrls()) : null);
        product.setFeatured(request.isFeatured());
        product.setPublished(request.isPublished());
        Product saved = productRepository.save(product);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "PRODUCT_UPDATED", "PRODUCT", String.valueOf(saved.getId()), "Updated product", saved.getSlug());
        return catalogService.getProductBySlug(saved.getSlug());
    }

    @Override
    @Transactional
    public void deleteProduct(Long productId, AuthenticatedPrincipal staff) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Product not found."));
        product.setPublished(false);
        productRepository.save(product);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "PRODUCT_UNPUBLISHED", "PRODUCT", String.valueOf(product.getId()), "Unpublished product", product.getSlug());
    }

    @Override
    @Transactional
    public CatalogDtos.ProductSkuDto createSku(Long productId, AdminDtos.SkuUpsertRequest request, AuthenticatedPrincipal staff) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Product not found."));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> ApiException.notFound("BRAND_NOT_FOUND", "Brand not found."));

        Map<String, String> opts = request.getOptions() != null ? new TreeMap<>(request.getOptions()) : new TreeMap<>();
        String combKey = brand.getId() + ":" + opts.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("|"));

        if (skuRepository.findByProductIdAndCombinationKey(productId, combKey).isPresent()) {
            throw ApiException.conflict("DUPLICATE_COMBINATION", "This brand and attribute combination already exists for this product.");
        }

        ProductSku sku = ProductSku.builder()
                .product(product)
                .brand(brand)
                .skuCode(request.getSkuCode().trim().toUpperCase())
                .combinationKey(combKey)
                .variantLabel(request.getVariantLabel().trim())
                .priceLkr(request.getPriceLkr())
                .physicalStock(Math.max(0, request.getInitialPhysicalStock()))
                .reservedStock(0)
                .lowStockThreshold(request.getLowStockThreshold())
                .barcode(request.getBarcode())
                .imageUrl(request.getImageUrl())
                .active(request.isActive())
                .options(opts)
                .build();
        ProductSku saved = skuRepository.save(sku);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "SKU_CREATED", "SKU", saved.getSkuCode(), "Created SKU", "price=" + saved.getPriceLkr());
        return catalogService.toSkuDto(saved);
    }

    @Override
    @Transactional
    public CatalogDtos.ProductSkuDto updateSku(Long skuId, AdminDtos.SkuUpsertRequest request, AuthenticatedPrincipal staff) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> ApiException.notFound("SKU_NOT_FOUND", "SKU not found."));
        BigDecimal oldPrice = sku.getPriceLkr();
        boolean oldActive = sku.isActive();
        sku.setVariantLabel(request.getVariantLabel().trim());
        sku.setPriceLkr(request.getPriceLkr());
        sku.setLowStockThreshold(request.getLowStockThreshold());
        sku.setBarcode(request.getBarcode());
        sku.setImageUrl(request.getImageUrl());
        sku.setActive(request.isActive());
        ProductSku saved = skuRepository.save(sku);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "SKU_UPDATED", "SKU", saved.getSkuCode(), "Updated SKU",
                "price: " + oldPrice + " -> " + saved.getPriceLkr() + ", active: " + oldActive + " -> " + saved.isActive());
        return catalogService.toSkuDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StockPageResult listStock(String q, boolean lowStockOnly, int page, int size) {
        Page<ProductSku> res = skuRepository.searchStock(clean(q), lowStockOnly,
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(Sort.Direction.ASC, "id")));
        return new StockPageResult(res.getContent().stream().map(catalogService::toSkuDto).toList(), meta(res));
    }

    @Override
    @Transactional(readOnly = true)
    public MovementPageResult listStockMovements(Long skuId, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<StockMovement> res = skuId != null
                ? stockMovementRepository.findBySkuIdOrderByCreatedAtDesc(skuId, pr)
                : stockMovementRepository.findAllByOrderByCreatedAtDesc(pr);
        return new MovementPageResult(res.getContent().stream().map(mapper::toStockMovementDto).toList(), meta(res));
    }

    @Override
    @Transactional
    public CatalogDtos.ProductSkuDto adjustStock(String requestId, AdminDtos.StockAdjustRequest request, AuthenticatedPrincipal staff) {
        return idempotencyService.executeIdempotent(
                "STAFF:" + staff.id(),
                "STOCK_ADJUST",
                requestId,
                request,
                200,
                CatalogDtos.ProductSkuDto.class,
                () -> doAdjustStock(request, staff)
        );
    }

    private CatalogDtos.ProductSkuDto doAdjustStock(AdminDtos.StockAdjustRequest request, AuthenticatedPrincipal staff) {
        StockMovementType type = parseEnum(StockMovementType.class, request.getMovementType());
        if (type == null || type == StockMovementType.RESERVATION || type == StockMovementType.RELEASE || type == StockMovementType.DISPATCH_DEDUCTION) {
            throw ApiException.badRequest("INVALID_MOVEMENT_TYPE", "Allowed manual movement types: RECEIPT, DAMAGE, ADJUSTMENT, RETURN_RESTOCK.");
        }
        List<ProductSku> locked = skuRepository.findAllByIdInForUpdate(List.of(request.getSkuId()));
        if (locked.isEmpty()) {
            throw ApiException.notFound("SKU_NOT_FOUND", "SKU not found.");
        }
        ProductSku sku = locked.get(0);
        int delta = request.getQuantityDelta();
        if (type == StockMovementType.DAMAGE && delta > 0) {
            delta = -delta;
        }
        int nextPhysical = sku.getPhysicalStock() + delta;
        if (nextPhysical < sku.getReservedStock()) {
            throw ApiException.conflict("NEGATIVE_AVAILABLE_STOCK",
                    "Adjustment would reduce physical stock (" + nextPhysical + ") below reserved stock (" + sku.getReservedStock() + ").");
        }
        sku.setPhysicalStock(nextPhysical);
        ProductSku saved = skuRepository.save(sku);
        stockMovementRepository.save(StockMovement.builder()
                .sku(saved)
                .movementType(type)
                .quantityDelta(delta)
                .physicalAfter(saved.getPhysicalStock())
                .reservedAfter(saved.getReservedStock())
                .referenceType("MANUAL")
                .referenceId(saved.getSkuCode())
                .reason(request.getReason().trim())
                .actorName(staff.displayName())
                .build());

        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "STOCK_ADJUSTED", "SKU", saved.getSkuCode(), request.getReason(), "delta=" + delta + ", physical=" + nextPhysical);
        return catalogService.toSkuDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentPageResult listPayments(int page, int size) {
        Page<OrderPayment> res = paymentRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new PaymentPageResult(res.getContent().stream().map(mapper::toPaymentDto).toList(), meta(res));
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderPaymentDto reconcilePayment(Long paymentId, AdminDtos.PaymentReconcileRequest request, AuthenticatedPrincipal staff) {
        OrderPayment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ApiException.notFound("PAYMENT_NOT_FOUND", "Payment record not found."));
        PaymentStatus next = parseEnum(PaymentStatus.class, request.getStatus());
        if (next == null) {
            throw ApiException.badRequest("INVALID_PAYMENT_STATUS", "Unsupported payment status.");
        }
        p.setStatus(next);
        p.setProviderReference(clean(request.getProviderReference()));
        p.setNotes(clean(request.getNotes()));
        if (next == PaymentStatus.COD_COLLECTED || next == PaymentStatus.PAID) {
            p.setCollectedBy(staff.displayName());
            p.setCollectedAt(Instant.now());
        }
        Order order = p.getOrder();
        order.setPaymentStatus(next);
        orderRepository.save(order);
        OrderPayment saved = paymentRepository.save(p);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "PAYMENT_RECONCILED", "ORDER", order.getOrderNumber(), clean(request.getNotes()), "paymentStatus -> " + next.name());
        return mapper.toPaymentDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public RefundPageResult listRefunds(int page, int size) {
        Page<OrderRefund> res = refundRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new RefundPageResult(res.getContent().stream().map(mapper::toRefundDto).toList(), meta(res));
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderRefundDto createRefund(String orderNumber, String requestId,
                                                         AdminDtos.RefundRequest request, AuthenticatedPrincipal staff) {
        return idempotencyService.executeIdempotent(
                "STAFF:" + staff.id(),
                "REFUND:" + orderNumber,
                requestId,
                request,
                201,
                CheckoutOrderDtos.OrderRefundDto.class,
                () -> doCreateRefund(orderNumber, request, staff)
        );
    }

    private CheckoutOrderDtos.OrderRefundDto doCreateRefund(String orderNumber, AdminDtos.RefundRequest request, AuthenticatedPrincipal staff) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        PaymentMethod method = parseEnum(PaymentMethod.class, request.getMethod());
        if (method == null) {
            throw ApiException.badRequest("INVALID_PAYMENT_METHOD", "Unsupported refund method.");
        }
        OrderRefund refund = refundRepository.save(OrderRefund.builder()
                .order(order)
                .status(RefundStatus.PROCESSED)
                .method(method)
                .amountLkr(request.getAmountLkr())
                .reason(request.getReason().trim())
                .inspectionNotes(clean(request.getInspectionNotes()))
                .reference(clean(request.getReference()))
                .processedBy(staff.displayName())
                .processedAt(Instant.now())
                .build());
        order.setPaymentStatus(request.getAmountLkr().compareTo(order.getTotalLkr()) >= 0
                ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
        orderRepository.save(order);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "REFUND_PROCESSED", "ORDER", orderNumber, request.getReason(), "amount=" + request.getAmountLkr());
        return mapper.toRefundDto(refund);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogDtos.CmsContentDto> listAllCms() {
        return cmsContentRepository.findAllByOrderByContentTypeAscDisplayOrderAscIdAsc()
                .stream().map(mapper::toCmsDto).toList();
    }

    @Override
    @Transactional
    public CatalogDtos.CmsContentDto upsertCms(AdminDtos.CmsUpsertRequest request, AuthenticatedPrincipal staff) {
        CmsContent entity = cmsContentRepository.findByContentKey(request.getContentKey().trim())
                .orElseGet(CmsContent::new);
        entity.setContentKey(request.getContentKey().trim());
        entity.setContentType(CmsContentType.valueOf(request.getContentType().trim().toUpperCase()));
        entity.setPublishStatus(ContentPublishStatus.valueOf(request.getPublishStatus().trim().toUpperCase()));
        entity.setEyebrowEn(request.getEyebrowEn());
        entity.setEyebrowSi(request.getEyebrowSi());
        entity.setTitleEn(request.getTitleEn().trim());
        entity.setTitleSi(request.getTitleSi().trim());
        entity.setBodyEn(request.getBodyEn());
        entity.setBodySi(request.getBodySi());
        entity.setCtaLabelEn(request.getCtaLabelEn());
        entity.setCtaLabelSi(request.getCtaLabelSi());
        entity.setCtaHref(request.getCtaHref());
        entity.setSecondaryCtaLabelEn(request.getSecondaryCtaLabelEn());
        entity.setSecondaryCtaLabelSi(request.getSecondaryCtaLabelSi());
        entity.setSecondaryCtaHref(request.getSecondaryCtaHref());
        entity.setImageUrl(request.getImageUrl());
        entity.setDisplayOrder(request.getDisplayOrder());
        CmsContent saved = cmsContentRepository.save(entity);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "CMS_UPDATED", "CMS", saved.getContentKey(), "Updated website content", "status=" + saved.getPublishStatus());
        return mapper.toCmsDto(saved);
    }

    @Override
    @Transactional
    public void deleteCms(Long contentId, AuthenticatedPrincipal staff) {
        CmsContent entity = cmsContentRepository.findById(contentId)
                .orElseThrow(() -> ApiException.notFound("CMS_NOT_FOUND", "Content item not found."));
        String key = entity.getContentKey();
        cmsContentRepository.delete(entity);
        auditService.record("STAFF", String.valueOf(staff.id()), staff.displayName(),
                "CMS_DELETED", "CMS", key, "Deleted website content", key);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogDtos.DeliveryZoneDto> listAllDeliveryZones() {
        return deliveryZoneRepository.findAllByOrderByFeeLkrAsc().stream().map(mapper::toDeliveryZoneDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogDtos.CourierPartnerDto> listAllCouriers() {
        return courierPartnerRepository.findAll().stream().map(mapper::toCourierDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDtos.AnalyticsDto getAnalytics(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(TimeUtil.COLOMBO);
        LocalDate start = from != null ? from : end.minusDays(30);
        Instant fromInst = start.atStartOfDay(TimeUtil.COLOMBO).toInstant();
        Instant toInst = end.plusDays(1).atStartOfDay(TimeUtil.COLOMBO).toInstant().minusNanos(1);

        List<Order> orders = orderRepository.findInPeriod(fromInst, toInst);
        List<Order> activeOrders = orders.stream().filter(o -> o.getStatus() != OrderStatus.CANCELLED).toList();

        BigDecimal collectedSales = BigDecimal.ZERO;
        BigDecimal totalOrderValue = BigDecimal.ZERO;
        Map<Long, Long> customerOrderCounts = new LinkedHashMap<>();
        Map<String, TopAgg> topMap = new LinkedHashMap<>();
        Map<String, CourierAgg> courierMap = new LinkedHashMap<>();

        long packSamples = 0;
        double totalPackHours = 0;
        long deliverySamples = 0;
        double totalDeliveryHours = 0;

        for (Order o : activeOrders) {
            totalOrderValue = totalOrderValue.add(o.getTotalLkr());
            if (o.getPaymentStatus() == PaymentStatus.PAID || o.getPaymentStatus() == PaymentStatus.COD_COLLECTED) {
                collectedSales = collectedSales.add(o.getTotalLkr());
            }
            customerOrderCounts.merge(o.getCustomer().getId(), 1L, Long::sum);
            for (OrderItem oi : o.getItems()) {
                int netQty = Math.max(0, oi.getQuantity() - oi.getCancelledQuantity());
                TopAgg agg = topMap.computeIfAbsent(oi.getSkuCode(), k -> new TopAgg(oi.getSkuCode(), oi.getProductTitle()));
                agg.units += netQty;
                agg.revenue = agg.revenue.add(oi.getUnitPriceLkr().multiply(BigDecimal.valueOf(netQty)));
            }
            for (Parcel p : o.getParcels()) {
                if (p.getPackedAt() != null) {
                    packSamples++;
                    totalPackHours += Duration.between(o.getPlacedAt(), p.getPackedAt()).toMinutes() / 60.0;
                }
                if (p.getHandedOverAt() != null && p.getDeliveredAt() != null) {
                    deliverySamples++;
                    totalDeliveryHours += Duration.between(p.getHandedOverAt(), p.getDeliveredAt()).toMinutes() / 60.0;
                }
                String cname = p.getCourierName() != null ? p.getCourierName() : "Unassigned";
                CourierAgg ca = courierMap.computeIfAbsent(cname, CourierAgg::new);
                ca.total++;
                if (p.getStatus() == ParcelStatus.DELIVERED) ca.delivered++;
                if (p.getStatus() == ParcelStatus.DELIVERY_FAILED || p.getStatus() == ParcelStatus.RETURNED) ca.failed++;
            }
        }

        BigDecimal refunds = refundRepository.findAll().stream()
                .filter(r -> r.getProcessedAt() != null && !r.getProcessedAt().isBefore(fromInst) && !r.getProcessedAt().isAfter(toInst))
                .map(OrderRefund::getAmountLkr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal aov = activeOrders.isEmpty()
                ? BigDecimal.ZERO
                : totalOrderValue.divide(BigDecimal.valueOf(activeOrders.size()), 2, RoundingMode.HALF_UP);

        long returning = customerOrderCounts.values().stream().filter(c -> c > 1).count();
        long blTotal = booklistRequestRepository.count();
        long blAccepted = booklistRequestRepository.countByStatusIn(List.of(BooklistStatus.ACCEPTED, BooklistStatus.CONVERTED));

        List<AdminDtos.TopProductRow> topRows = topMap.values().stream()
                .sorted((a, b) -> Long.compare(b.units, a.units))
                .limit(10)
                .map(t -> AdminDtos.TopProductRow.builder()
                        .skuCode(t.skuCode)
                        .title(t.title)
                        .unitsSold(t.units)
                        .revenueLkr(mapper.money(t.revenue))
                        .build())
                .toList();

        List<AdminDtos.CourierStatRow> courierRows = courierMap.values().stream()
                .map(c -> AdminDtos.CourierStatRow.builder()
                        .courierName(c.name)
                        .parcelCount(c.total)
                        .deliveredCount(c.delivered)
                        .failedCount(c.failed)
                        .failedRatePercent(c.total == 0 ? 0.0 : Math.round((c.failed * 10000.0 / c.total)) / 100.0)
                        .build())
                .toList();

        return AdminDtos.AnalyticsDto.builder()
                .orderCount(activeOrders.size())
                .collectedSalesLkr(mapper.money(collectedSales))
                .refundsLkr(mapper.money(refunds))
                .averageOrderValueLkr(mapper.money(aov))
                .returningCustomers(returning)
                .booklistsTotal(blTotal)
                .booklistsAccepted(blAccepted)
                .averagePackHours(packSamples == 0 ? 0.0 : Math.round((totalPackHours / packSamples) * 100.0) / 100.0)
                .averageDeliveryHours(deliverySamples == 0 ? 0.0 : Math.round((totalDeliveryHours / deliverySamples) * 100.0) / 100.0)
                .topProducts(topRows)
                .courierStats(courierRows)
                .methodologyNote("Asia/Colombo date boundaries; excludes CANCELLED orders from sales/AOV; collected sales counts PAID and COD_COLLECTED.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportAnalyticsCsv(LocalDate from, LocalDate to) {
        AdminDtos.AnalyticsDto dto = getAnalytics(from, to);
        StringBuilder sb = new StringBuilder();
        sb.append("Metric,Value\n");
        sb.append("Order Count,").append(dto.getOrderCount()).append("\n");
        sb.append("Collected Sales (LKR),").append(dto.getCollectedSalesLkr()).append("\n");
        sb.append("Refunds (LKR),").append(dto.getRefundsLkr()).append("\n");
        sb.append("Average Order Value (LKR),").append(dto.getAverageOrderValueLkr()).append("\n");
        sb.append("Returning Customers,").append(dto.getReturningCustomers()).append("\n");
        sb.append("Booklists Accepted,").append(dto.getBooklistsAccepted()).append("/").append(dto.getBooklistsTotal()).append("\n");
        sb.append("\nTop Products\nSKU,Title,Units Sold,Revenue (LKR)\n");
        for (AdminDtos.TopProductRow r : dto.getTopProducts()) {
            sb.append(r.getSkuCode()).append(",\"").append(r.getTitle().replace("\"", "\"\"")).append("\",")
                    .append(r.getUnitsSold()).append(",").append(r.getRevenueLkr()).append("\n");
        }
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuthDtos.StaffProfileDto> listStaff() {
        return staffUserRepository.findAll().stream().map(mapper::toStaffProfile).toList();
    }

    @Override
    @Transactional
    public AuthDtos.StaffProfileDto createStaff(AdminDtos.StaffCreateRequest request, AuthenticatedPrincipal actor) {
        String uname = request.getUsername().trim().toLowerCase();
        if (staffUserRepository.findByUsername(uname).isPresent()) {
            throw ApiException.conflict("DUPLICATE_USERNAME", "Staff username already exists.");
        }
        Set<StaffRole> roles = request.getRoles().stream()
                .map(r -> StaffRole.valueOf(r.trim().toUpperCase()))
                .collect(Collectors.toSet());
        StaffUser saved = staffUserRepository.save(StaffUser.builder()
                .username(uname)
                .fullName(request.getFullName().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .roles(roles)
                .active(true)
                .build());
        auditService.record("STAFF", String.valueOf(actor.id()), actor.displayName(),
                "STAFF_CREATED", "STAFF", uname, "Created staff account", "roles=" + roles);
        return mapper.toStaffProfile(saved);
    }

    @Override
    @Transactional
    public AuthDtos.StaffProfileDto updateStaffRoles(Long staffId, AdminDtos.StaffRoleUpdateRequest request, AuthenticatedPrincipal actor) {
        StaffUser target = staffUserRepository.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("STAFF_NOT_FOUND", "Staff user not found."));
        Set<StaffRole> roles = request.getRoles().stream()
                .map(r -> StaffRole.valueOf(r.trim().toUpperCase()))
                .collect(Collectors.toSet());
        target.setRoles(roles);
        target.setActive(request.isActive());
        StaffUser saved = staffUserRepository.save(target);
        auditService.record("STAFF", String.valueOf(actor.id()), actor.displayName(),
                "STAFF_UPDATED", "STAFF", target.getUsername(), "Updated staff roles/status",
                "roles=" + roles + ", active=" + saved.isActive());
        return mapper.toStaffProfile(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuditPageResult listAuditLogs(int page, int size) {
        var res = auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new AuditPageResult(res.getContent().stream().map(mapper::toAuditLogDto).toList(), meta(res));
    }

    private String defaultSummaryEn(Parcel p, ParcelStatus s) {
        return switch (s) {
            case PACKED -> "Parcel " + p.getParcelNumber() + " packed and sealed.";
            case HANDED_TO_COURIER -> "Handed over to " + (p.getCourierName() != null ? p.getCourierName() : "courier")
                    + (p.getTrackingReference() != null ? " (Ref: " + p.getTrackingReference() + ")" : "") + ".";
            case IN_TRANSIT -> "Parcel is in transit with the courier.";
            case OUT_FOR_DELIVERY -> "Parcel is out for delivery with a driver.";
            case DELIVERED -> "Delivered to recipient" + (p.getProofSummary() != null ? " (" + p.getProofSummary() + ")" : "") + ".";
            case DELIVERY_FAILED -> "Delivery attempt failed" + (p.getFailureReason() != null ? ": " + p.getFailureReason() : ".");
            case DELAYED -> "Delivery delayed" + (p.getFailureReason() != null ? ": " + p.getFailureReason() : ".");
            case RETURN_IN_PROGRESS -> "Parcel return to warehouse in progress.";
            case RETURNED -> "Parcel returned to ClassKit warehouse.";
            default -> "Parcel status updated to " + s.name();
        };
    }

    private String defaultSummarySi(Parcel p, ParcelStatus s) {
        return switch (s) {
            case PACKED -> p.getParcelNumber() + " පාර්සලය ඇසුරුම් කර මුද්‍රා තබන ලදී.";
            case HANDED_TO_COURIER -> "කුරියර් සේවාව වෙත භාර දෙන ලදී.";
            case IN_TRANSIT -> "පාර්සලය ප්‍රවාහනය වෙමින් පවතී.";
            case OUT_FOR_DELIVERY -> "පාර්සලය බෙදාහැරීම සඳහා පිටත් වී ඇත.";
            case DELIVERED -> "පාර්සලය ලබාදෙන ලදී.";
            case DELIVERY_FAILED -> "බෙදාහැරීම අසාර්ථක විය.";
            case DELAYED -> "බෙදාහැරීම ප්‍රමාද වී ඇත.";
            case RETURN_IN_PROGRESS -> "පාර්සලය ආපසු එවමින් පවතී.";
            case RETURNED -> "පාර්සලය ගබඩාවට ආපසු ලැබුණි.";
            default -> "පාර්සල් තත්ත්වය යාවත්කාලීන කරන ලදී.";
        };
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String val) {
        if (val == null || val.isBlank()) return null;
        try {
            return Enum.valueOf(type, val.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String clean(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private StandardResponse.PaginationMeta meta(Page<?> p) {
        return StandardResponse.PaginationMeta.builder()
                .pageNumber(p.getNumber())
                .pageSize(p.getSize())
                .totalRecords(p.getTotalElements())
                .pageCount(p.getTotalPages())
                .build();
    }

    private static class TopAgg {
        final String skuCode;
        final String title;
        long units = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        TopAgg(String skuCode, String title) {
            this.skuCode = skuCode;
            this.title = title;
        }
    }

    private static class CourierAgg {
        final String name;
        long total = 0;
        long delivered = 0;
        long failed = 0;

        CourierAgg(String name) {
            this.name = name;
        }
    }
}
