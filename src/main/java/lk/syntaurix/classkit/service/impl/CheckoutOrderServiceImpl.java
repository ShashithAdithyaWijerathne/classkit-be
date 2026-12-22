package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.client.SmsLenzClient;
import lk.syntaurix.classkit.config.AppProperties;
import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.BooklistQuote;
import lk.syntaurix.classkit.entity.BooklistQuoteItem;
import lk.syntaurix.classkit.entity.BooklistRequest;
import lk.syntaurix.classkit.entity.Cart;
import lk.syntaurix.classkit.entity.CartItem;
import lk.syntaurix.classkit.entity.CheckoutQuote;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.CustomerAddress;
import lk.syntaurix.classkit.entity.DeliveryZone;
import lk.syntaurix.classkit.entity.Kit;
import lk.syntaurix.classkit.entity.KitAlternativeOption;
import lk.syntaurix.classkit.entity.KitItem;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.entity.OrderPayment;
import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.entity.StockMovement;
import lk.syntaurix.classkit.enums.BooklistStatus;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.enums.ParcelStatus;
import lk.syntaurix.classkit.enums.PaymentMethod;
import lk.syntaurix.classkit.enums.PaymentStatus;
import lk.syntaurix.classkit.enums.StockMovementType;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.BooklistQuoteRepository;
import lk.syntaurix.classkit.repo.BooklistRequestRepository;
import lk.syntaurix.classkit.repo.CartRepository;
import lk.syntaurix.classkit.repo.CheckoutQuoteRepository;
import lk.syntaurix.classkit.repo.CustomerAddressRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.DeliveryZoneRepository;
import lk.syntaurix.classkit.repo.OrderPaymentRepository;
import lk.syntaurix.classkit.repo.OrderRefundRepository;
import lk.syntaurix.classkit.repo.OrderRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.StockMovementRepository;
import lk.syntaurix.classkit.service.CheckoutOrderService;
import lk.syntaurix.classkit.service.IdempotencyService;
import lk.syntaurix.classkit.service.NotificationService;
import lk.syntaurix.classkit.util.PhoneNumberUtil;
import lk.syntaurix.classkit.util.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckoutOrderServiceImpl implements CheckoutOrderService {

    private final AppProperties appProperties;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final CheckoutQuoteRepository checkoutQuoteRepository;
    private final ProductSkuRepository skuRepository;
    private final BooklistQuoteRepository booklistQuoteRepository;
    private final BooklistRequestRepository booklistRequestRepository;
    private final OrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final OrderRefundRepository refundRepository;
    private final StockMovementRepository stockMovementRepository;
    private final IdempotencyService idempotencyService;
    private final NotificationService notificationService;
    private final SmsLenzClient smsLenzClient;
    private final ClassKitMapper mapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public CheckoutOrderDtos.CheckoutQuoteDto createCheckoutQuote(Long customerId, CheckoutOrderDtos.CheckoutQuoteRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));

        String district = request.getDistrict();
        if (request.getAddressId() != null) {
            CustomerAddress addr = addressRepository.findByIdAndCustomerId(request.getAddressId(), customerId)
                    .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Selected address not found."));
            district = addr.getDistrict();
        }
        DeliveryZone zone = resolveDeliveryZone(district);

        List<CheckoutOrderDtos.CheckoutQuoteLineDto> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        Map<Long, Integer> stock = new LinkedHashMap<>();
        String sourceType = "CART";
        Long booklistQuoteId = null;

        if (request.getBooklistQuoteId() != null) {
            sourceType = "BOOKLIST";
            booklistQuoteId = request.getBooklistQuoteId();
            BooklistQuote bq = booklistQuoteRepository.findById(booklistQuoteId)
                    .orElseThrow(() -> ApiException.notFound("BOOKLIST_QUOTE_NOT_FOUND", "Booklist quote not found."));
            BooklistRequest br = bq.getBooklistRequest();
            if (!br.getCustomer().getId().equals(customerId)) {
                throw ApiException.forbidden("FORBIDDEN", "You cannot access this booklist quote.");
            }
            if (!bq.isAccepted() || bq.isSuperseded() || br.getStatus() == BooklistStatus.CONVERTED) {
                throw ApiException.conflict("BOOKLIST_QUOTE_INVALID", "This booklist quote is not eligible for checkout.");
            }
            if (bq.getExpiresAt().isBefore(Instant.now())) {
                throw ApiException.conflict("BOOKLIST_QUOTE_EXPIRED", "This booklist quote has expired.");
            }

            for (BooklistQuoteItem item : bq.getItems()) {
                ProductSku sku = item.getSku();
                stock.put(sku.getId(), sku.isActive() ? sku.getAvailableStock() : 0);
                boolean avail = stock.get(sku.getId()) >= item.getQuantity();

                BigDecimal lineTotal = sku.getPriceLkr().multiply(BigDecimal.valueOf(item.getQuantity()));
                subtotal = subtotal.add(lineTotal);
                lines.add(CheckoutOrderDtos.CheckoutQuoteLineDto.builder()
                        .itemType("SKU")
                        .skuId(sku.getId())
                        .skuCode(sku.getSkuCode())
                        .title(sku.getProduct().getTitleEn())
                        .brandName(sku.getBrand().getName())
                        .variantLabel(sku.getVariantLabel())
                        .quantity(item.getQuantity())
                        .unitPriceLkr(mapper.money(sku.getPriceLkr()))
                        .lineTotalLkr(mapper.money(lineTotal))
                        .available(avail)
                        .availabilityNote(avail ? "In stock" : "Only " + stock.get(sku.getId()) + " available")
                        .build());
            }
        } else {
            Cart cart = cartRepository.findByCustomerId(customerId)
                    .orElseThrow(() -> ApiException.badRequest("CART_EMPTY", "Your cart is empty."));
            if (cart.getItems().isEmpty()) {
                throw ApiException.badRequest("CART_EMPTY", "Your cart is empty.");
            }
            for (CartItem ci : cart.getItems()) {
                if ("SKU".equals(ci.getItemType()) && ci.getSku() != null) {
                    ProductSku sku = ci.getSku();
                    stock.put(sku.getId(), sku.isActive() ? sku.getAvailableStock() : 0);
                    boolean avail = stock.get(sku.getId()) >= ci.getQuantity();

                    BigDecimal lineTotal = sku.getPriceLkr().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    subtotal = subtotal.add(lineTotal);
                    lines.add(CheckoutOrderDtos.CheckoutQuoteLineDto.builder()
                            .itemType("SKU")
                            .skuId(sku.getId())
                            .skuCode(sku.getSkuCode())
                            .title(sku.getProduct().getTitleEn())
                            .brandName(sku.getBrand().getName())
                            .variantLabel(sku.getVariantLabel())
                            .quantity(ci.getQuantity())
                            .unitPriceLkr(mapper.money(sku.getPriceLkr()))
                            .lineTotalLkr(mapper.money(lineTotal))
                            .available(avail)
                            .availabilityNote(avail ? "In stock" : "Only " + stock.get(sku.getId()) + " available")
                            .build());
                } else if ("KIT".equals(ci.getItemType()) && ci.getKit() != null) {
                    Kit kit = ci.getKit();
                    Map<Long, Long> selections = parseSelections(ci.getKitSelectionsJson());
                    Map<Long, Integer> components = new LinkedHashMap<>();
                    for (KitItem item : kit.getItems()) {
                        ProductSku chosen = resolveKitItemSku(item, selections);
                        addUnits(components, chosen.getId(), item.getQuantity(), 1);
                        stock.put(chosen.getId(), chosen.isActive() ? chosen.getAvailableStock() : 0);
                    }
                    int kitAvail = computeKitAvailability(components, stock);
                    boolean avail = kit.isPublished() && kitAvail >= ci.getQuantity();

                    BigDecimal lineTotal = kit.getPriceLkr().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    subtotal = subtotal.add(lineTotal);
                    lines.add(CheckoutOrderDtos.CheckoutQuoteLineDto.builder()
                            .itemType("KIT")
                            .kitId(kit.getId())
                            .componentsPerKit(components)
                            .skuCode(kit.getGradeCode())
                            .title(kit.getTitleEn())
                            .brandName("ClassKit Bundle")
                            .variantLabel(kit.getGradeCode())
                            .quantity(ci.getQuantity())
                            .unitPriceLkr(mapper.money(kit.getPriceLkr()))
                            .lineTotalLkr(mapper.money(lineTotal))
                            .available(avail)
                            .availabilityNote(avail ? "In stock" : "Only " + kitAvail + " kit(s) available")
                            .build());
                }
            }
        }

        boolean allAvailable = checkSharedStock(lines, stock);
        BigDecimal shippingFee = ShippingPolicy.fee(zone, subtotal);
        BigDecimal total = subtotal.add(shippingFee);
        Instant expiresAt = Instant.now().plusSeconds(900);

        String quoteToken = UUID.randomUUID().toString();
        CheckoutQuote saved = checkoutQuoteRepository.save(CheckoutQuote.builder()
                .quoteToken(quoteToken)
                .customer(customer)
                .sourceType(sourceType)
                .booklistQuoteId(booklistQuoteId)
                .deliveryZoneId(zone.getId())
                .subtotalLkr(subtotal)
                .shippingFeeLkr(shippingFee)
                .discountLkr(BigDecimal.ZERO)
                .totalLkr(total)
                .linesSnapshotJson(toJson(lines))
                .expiresAt(expiresAt)
                .consumed(false)
                .build());

        List<String> enabledPayments = new ArrayList<>();
        if (appProperties.getProviders().getPayment().isCodEnabled()) {
            enabledPayments.add(PaymentMethod.COD.name());
        }
        if (appProperties.getProviders().getPayment().isOnlineEnabled()) {
            enabledPayments.add(PaymentMethod.ONLINE_CARD.name());
        }

        return CheckoutOrderDtos.CheckoutQuoteDto.builder()
                .quoteToken(saved.getQuoteToken())
                .sourceType(sourceType)
                .booklistQuoteId(booklistQuoteId)
                .deliveryZoneNameEn(zone.getNameEn())
                .deliveryZoneNameSi(zone.getNameSi())
                .subtotalLkr(mapper.money(subtotal))
                .shippingFeeLkr(mapper.money(shippingFee))
                .discountLkr(mapper.money(BigDecimal.ZERO))
                .totalLkr(mapper.money(total))
                .currency("LKR")
                .expiresAt(TimeUtil.formatColombo(expiresAt))
                .enabledPaymentMethods(enabledPayments)
                .allItemsAvailable(allAvailable)
                .lines(lines)
                .build();
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderDetailDto placeOrder(Long customerId, String requestId, CheckoutOrderDtos.CheckoutOrderRequest request) {
        return idempotencyService.executeIdempotent(
                "CUSTOMER:" + customerId,
                "CHECKOUT_ORDER",
                requestId,
                request,
                201,
                CheckoutOrderDtos.OrderDetailDto.class,
                () -> doPlaceOrder(customerId, request)
        );
    }

    private CheckoutOrderDtos.OrderDetailDto doPlaceOrder(Long customerId, CheckoutOrderDtos.CheckoutOrderRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));

        CheckoutQuote quote = checkoutQuoteRepository.findByQuoteTokenAndCustomerId(request.getQuoteToken(), customerId)
                .orElseThrow(() -> ApiException.badRequest("QUOTE_NOT_FOUND", "Checkout quote not found. Please review your cart."));

        if (quote.isConsumed() || quote.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.conflict("QUOTE_EXPIRED", "Your checkout summary expired. Please review updated totals.");
        }

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(request.getPaymentMethod().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("INVALID_PAYMENT_METHOD", "Unsupported payment method.");
        }
        if (method == PaymentMethod.COD && !appProperties.getProviders().getPayment().isCodEnabled()) {
            throw ApiException.badRequest("PAYMENT_DISABLED", "Cash on Delivery is currently disabled.");
        }
        if (method == PaymentMethod.ONLINE_CARD && !appProperties.getProviders().getPayment().isOnlineEnabled()) {
            throw ApiException.badRequest("PAYMENT_DISABLED", "Online card payments are not yet configured.");
        }

        DeliveryAddressSnapshot addrSnap = resolveAddressSnapshot(customerId, request);
        DeliveryZone zone = resolveDeliveryZone(addrSnap.district());
        ShippingPolicy.verify(quote, zone);

        // Gather all required SKU reservations in deterministic ID order
        Map<Long, Integer> skuReservations = new LinkedHashMap<>();
        List<OrderItem> orderItems = new ArrayList<>();
        Map<OrderItem, Map<Long, Integer>> kitContents = new java.util.IdentityHashMap<>();
        BigDecimal recomputedSubtotal = BigDecimal.ZERO;
        BooklistRequest sourceBooklist = null;

        if ("BOOKLIST".equals(quote.getSourceType())) {
            BooklistQuote bq = booklistQuoteRepository.findById(quote.getBooklistQuoteId())
                    .orElseThrow(() -> ApiException.notFound("BOOKLIST_QUOTE_NOT_FOUND", "Booklist quote not found."));
            sourceBooklist = bq.getBooklistRequest();
            if (sourceBooklist.getStatus() == BooklistStatus.CONVERTED) {
                throw ApiException.conflict("BOOKLIST_ALREADY_CONVERTED", "This booklist quote has already been converted to an order.");
            }
            for (BooklistQuoteItem bqi : bq.getItems()) {
                ProductSku sku = bqi.getSku();
                addUnits(skuReservations, sku.getId(), bqi.getQuantity(), 1);
                BigDecimal lineTotal = sku.getPriceLkr().multiply(BigDecimal.valueOf(bqi.getQuantity()));
                recomputedSubtotal = recomputedSubtotal.add(lineTotal);
                orderItems.add(OrderItem.builder()
                        .itemType("SKU")
                        .skuId(sku.getId())
                        .skuCode(sku.getSkuCode())
                        .productTitle(sku.getProduct().getTitleEn())
                        .brandName(sku.getBrand().getName())
                        .variantLabel(sku.getVariantLabel())
                        .optionsSnapshotJson(toJson(sku.getOptions()))
                        .unitPriceLkr(sku.getPriceLkr())
                        .quantity(bqi.getQuantity())
                        .lineTotalLkr(lineTotal)
                        .build());
            }
        } else {
            Cart cart = cartRepository.findByCustomerId(customerId)
                    .orElseThrow(() -> ApiException.badRequest("CART_EMPTY", "Your cart is empty."));
            if (cart.getItems().isEmpty()) {
                throw ApiException.badRequest("CART_EMPTY", "Your cart is empty.");
            }
            for (CartItem ci : cart.getItems()) {
                if ("SKU".equals(ci.getItemType()) && ci.getSku() != null) {
                    ProductSku sku = ci.getSku();
                    addUnits(skuReservations, sku.getId(), ci.getQuantity(), 1);
                    BigDecimal lineTotal = sku.getPriceLkr().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    recomputedSubtotal = recomputedSubtotal.add(lineTotal);
                    orderItems.add(OrderItem.builder()
                            .itemType("SKU")
                            .skuId(sku.getId())
                            .skuCode(sku.getSkuCode())
                            .productTitle(sku.getProduct().getTitleEn())
                            .brandName(sku.getBrand().getName())
                            .variantLabel(sku.getVariantLabel())
                            .optionsSnapshotJson(toJson(sku.getOptions()))
                            .unitPriceLkr(sku.getPriceLkr())
                            .quantity(ci.getQuantity())
                            .lineTotalLkr(lineTotal)
                            .build());
                } else if ("KIT".equals(ci.getItemType()) && ci.getKit() != null) {
                    Kit kit = ci.getKit();
                    Map<Long, Long> selections = parseSelections(ci.getKitSelectionsJson());
                    Map<Long, Integer> components = new LinkedHashMap<>();
                    List<String> kitComp = new ArrayList<>();
                    for (KitItem ki : kit.getItems()) {
                        ProductSku chosen = resolveKitItemSku(ki, selections);
                        addUnits(components, chosen.getId(), ki.getQuantity(), 1);
                        addUnits(skuReservations, chosen.getId(), ki.getQuantity(), ci.getQuantity());
                        kitComp.add(ki.getQuantity() + "x " + chosen.getSkuCode() + " (" + chosen.getProduct().getTitleEn() + " - " + chosen.getVariantLabel() + ")");
                    }
                    BigDecimal lineTotal = kit.getPriceLkr().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    recomputedSubtotal = recomputedSubtotal.add(lineTotal);
                    OrderItem pack = OrderItem.builder()
                            .itemType("KIT")
                            .kitId(kit.getId())
                            .skuCode(kit.getGradeCode())
                            .productTitle(kit.getTitleEn())
                            .brandName("ClassKit Bundle")
                            .variantLabel(kit.getGradeCode())
                            .kitCompositionJson(toJson(kitComp))
                            .optionsSnapshotJson(ParcelStock.snapshot(objectMapper, components))
                            .unitPriceLkr(kit.getPriceLkr())
                            .quantity(ci.getQuantity())
                            .lineTotalLkr(lineTotal)
                            .build();
                    orderItems.add(pack);
                    kitContents.put(pack, components);
                }
            }
        }

        if (recomputedSubtotal.compareTo(quote.getSubtotalLkr()) != 0) {
            throw ApiException.conflict("QUOTE_PRICE_CHANGED",
                    "Item prices changed since your quote was generated. Please review your updated checkout summary.");
        }

        CheckoutLines.verify(objectMapper, quote.getLinesSnapshotJson(), orderItems, kitContents);

        // Lock SKUs in ascending ID order to prevent deadlocks
        List<Long> sortedIds = new ArrayList<>(new TreeSet<>(skuReservations.keySet()));
        List<ProductSku> lockedSkus = skuRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, ProductSku> lockedMap = new LinkedHashMap<>();
        for (ProductSku s : lockedSkus) {
            lockedMap.put(s.getId(), s);
        }

        for (Map.Entry<Long, Integer> entry : skuReservations.entrySet()) {
            ProductSku sku = lockedMap.get(entry.getKey());
            int needed = entry.getValue();
            if (sku == null || !sku.isActive() || sku.getAvailableStock() < needed) {
                int avail = sku == null ? 0 : sku.getAvailableStock();
                String label = sku == null ? "Selected item" : sku.getProduct().getTitleEn() + " (" + sku.getVariantLabel() + ")";
                throw ApiException.conflict("INSUFFICIENT_STOCK",
                        label + " has only " + avail + " unit(s) available. Please review your cart.");
            }
        }

        String orderNumber = generateOrderNumber();
        Instant now = Instant.now();

        for (Map.Entry<Long, Integer> entry : skuReservations.entrySet()) {
            ProductSku sku = lockedMap.get(entry.getKey());
            int qty = entry.getValue();
            sku.setReservedStock(sku.getReservedStock() + qty);
            skuRepository.save(sku);
            stockMovementRepository.save(StockMovement.builder()
                    .sku(sku)
                    .movementType(StockMovementType.RESERVATION)
                    .quantityDelta(qty)
                    .physicalAfter(sku.getPhysicalStock())
                    .reservedAfter(sku.getReservedStock())
                    .referenceType("ORDER")
                    .referenceId(orderNumber)
                    .reason("Stock reserved for order " + orderNumber)
                    .actorName(customer.getFullName())
                    .build());
        }

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .customer(customer)
                .status(OrderStatus.PLACED)
                .paymentStatus(method == PaymentMethod.COD ? PaymentStatus.COD_PENDING : PaymentStatus.PENDING)
                .paymentMethod(method)
                .currency("LKR")
                .subtotalLkr(quote.getSubtotalLkr())
                .shippingFeeLkr(quote.getShippingFeeLkr())
                .discountLkr(quote.getDiscountLkr())
                .totalLkr(quote.getTotalLkr())
                .deliveryRecipientName(addrSnap.recipientName())
                .deliveryContactMobile(addrSnap.contactMobile())
                .deliveryAddressLine1(addrSnap.line1())
                .deliveryAddressLine2(addrSnap.line2())
                .deliveryCity(addrSnap.city())
                .deliveryDistrict(addrSnap.district())
                .deliveryPostalCode(addrSnap.postalCode())
                .deliveryZoneName(zone.getNameEn())
                .deliveryNotes(request.getDeliveryNotes())
                .estimatedDeliveryDate(LocalDate.now(TimeUtil.COLOMBO).plusDays(zone.getEstimatedDaysMax()))
                .placedAt(now)
                .sourceBooklistId(sourceBooklist != null ? sourceBooklist.getId() : null)
                .build();

        for (OrderItem oi : orderItems) {
            oi.setOrder(order);
            order.getItems().add(oi);
        }

        Order savedOrder = orderRepository.save(order);

        paymentRepository.save(OrderPayment.builder()
                .order(savedOrder)
                .method(method)
                .status(savedOrder.getPaymentStatus())
                .amountLkr(savedOrder.getTotalLkr())
                .notes(method == PaymentMethod.COD ? "Cash on Delivery pending collection" : "Awaiting payment")
                .build());

        quote.setConsumed(true);
        checkoutQuoteRepository.save(quote);

        if (sourceBooklist != null) {
            sourceBooklist.setStatus(BooklistStatus.CONVERTED);
            sourceBooklist.setConvertedOrderNumber(orderNumber);
            booklistRequestRepository.save(sourceBooklist);
        } else {
            cartRepository.findByCustomerId(customerId).ifPresent(c -> {
                c.getItems().clear();
                cartRepository.save(c);
            });
        }

        notificationService.notifyCustomer(
                customer,
                "ORDER_PLACED",
                "Order " + orderNumber + " placed",
                orderNumber + " ඇණවුම ලැබී ඇත",
                "We received your order of LKR " + mapper.money(savedOrder.getTotalLkr()) + " and will confirm it shortly.",
                "රු. " + mapper.money(savedOrder.getTotalLkr()) + " ක ඔබගේ ඇණවුම ලැබී ඇත.",
                "/account/orders/" + orderNumber
        );

        smsLenzClient.sendSms(customer.getMobileNumber(), buildOrderBillSms(savedOrder));

        return toOrderDetailDto(savedOrder, false);
    }

    private String buildOrderBillSms(Order o) {
        StringBuilder sb = new StringBuilder();
        sb.append("ClassKit Order ").append(o.getOrderNumber()).append("\n");
        for (OrderItem i : o.getItems()) {
            sb.append(i.getQuantity()).append("x ").append(i.getProductTitle())
                    .append(" - LKR ").append(mapper.money(i.getLineTotalLkr())).append("\n");
        }
        sb.append("Delivery: LKR ").append(mapper.money(o.getShippingFeeLkr())).append("\n");
        sb.append("Total: LKR ").append(mapper.money(o.getTotalLkr())).append("\n");
        sb.append("Payment: ").append(o.getPaymentMethod().name());
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderPageResult listCustomerOrders(Long customerId, int page, int size) {
        Page<Order> result = orderRepository.findByCustomerIdOrderByPlacedAtDesc(
                customerId, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        List<CheckoutOrderDtos.OrderSummaryDto> items = result.getContent().stream()
                .map(this::toOrderSummaryDto)
                .toList();
        return new OrderPageResult(items, StandardResponse.PaginationMeta.builder()
                .pageNumber(result.getNumber())
                .pageSize(result.getSize())
                .totalRecords(result.getTotalElements())
                .pageCount(result.getTotalPages())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutOrderDtos.OrderDetailDto getCustomerOrder(Long customerId, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndCustomerId(orderNumber, customerId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        return toOrderDetailDto(order, false);
    }

    @Override
    @Transactional
    public CheckoutOrderDtos.OrderDetailDto cancelCustomerOrder(Long customerId, String orderNumber, String reason) {
        Order order = orderRepository.findLockedByOrderNumberAndCustomerId(orderNumber, customerId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));

        if (order.getStatus() != OrderStatus.PLACED && order.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("CANCELLATION_NOT_ALLOWED",
                    "This order is already being packed or dispatched. Please open a support request for assistance.");
        }
        if (!allParcelsPending(order)) {
            throw ApiException.conflict("CANCELLATION_NOT_ALLOWED",
                    "Parcels have already entered packing. Please submit a support request.");
        }

        releaseReservedStockForOrder(order, order.getCustomer().getFullName(), "Customer cancelled order");
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by customer");
        if (order.getPaymentStatus() == PaymentStatus.COD_PENDING || order.getPaymentStatus() == PaymentStatus.PENDING) {
            order.setPaymentStatus(PaymentStatus.VOIDED);
        }
        Order saved = orderRepository.save(order);

        notificationService.notifyCustomer(
                order.getCustomer(),
                "ORDER_CANCELLED",
                "Order " + orderNumber + " cancelled",
                orderNumber + " ඇණවුම අවලංගු කරන ලදී",
                "Your order has been cancelled and reserved items were released.",
                "ඔබගේ ඇණවුම අවලංගු කරන ලදී.",
                "/account/orders/" + orderNumber
        );

        return toOrderDetailDto(saved, false);
    }

    private static ApiException reservationConflict() {
        return ApiException.conflict("RESERVATION_CONFLICT",
                "Stock reservations need review. Please contact support before cancelling.");
    }

    public void releaseReservedStockForOrder(Order order, String actorName, String reason) {
        // The catalog may have changed and a pack can contain selected alternatives.
        Map<Long, Integer> releaseMap = new LinkedHashMap<>();
        for (StockMovement movement : stockMovementRepository.findByReferenceTypeAndReferenceId(
                "ORDER", order.getOrderNumber())) {
            if (movement.getMovementType() != StockMovementType.RESERVATION
                    || movement.getQuantityDelta() <= 0) {
                throw reservationConflict();
            }
            releaseMap.merge(movement.getSku().getId(), movement.getQuantityDelta(), Math::addExact);
        }
        if (releaseMap.isEmpty()) throw reservationConflict();

        List<Long> sortedIds = new ArrayList<>(new TreeSet<>(releaseMap.keySet()));
        List<ProductSku> locked = skuRepository.findAllByIdInForUpdate(sortedIds);
        if (locked.size() != sortedIds.size()) throw reservationConflict();
        for (ProductSku sku : locked) {
            if (sku.getReservedStock() < releaseMap.get(sku.getId())) throw reservationConflict();
        }
        for (OrderItem item : order.getItems()) {
            item.setCancelledQuantity(item.getQuantity());
        }
        for (ProductSku sku : locked) {
            int rel = releaseMap.get(sku.getId());
            if (rel > 0) {
                sku.setReservedStock(sku.getReservedStock() - rel);
                skuRepository.save(sku);
                stockMovementRepository.save(StockMovement.builder()
                        .sku(sku)
                        .movementType(StockMovementType.RELEASE)
                        .quantityDelta(-rel)
                        .physicalAfter(sku.getPhysicalStock())
                        .reservedAfter(sku.getReservedStock())
                        .referenceType("ORDER")
                        .referenceId(order.getOrderNumber())
                        .reason(reason)
                        .actorName(actorName)
                        .build());
            }
        }
    }

    @Override
    public CheckoutOrderDtos.OrderSummaryDto toOrderSummaryDto(Order o) {
        return CheckoutOrderDtos.OrderSummaryDto.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .status(o.getStatus().name())
                .paymentStatus(o.getPaymentStatus().name())
                .paymentMethod(o.getPaymentMethod().name())
                .totalLkr(mapper.money(o.getTotalLkr()))
                .currency(o.getCurrency())
                .placedAt(TimeUtil.formatColombo(o.getPlacedAt()))
                .estimatedDeliveryDate(o.getEstimatedDeliveryDate() != null ? o.getEstimatedDeliveryDate().toString() : null)
                .itemCount(o.getItems().size())
                .parcelCount(o.getParcels().size())
                .customerName(o.getCustomer().getFullName())
                .customerMobile(o.getCustomer().getMobileNumber())
                .build();
    }

    @Override
    public CheckoutOrderDtos.OrderDetailDto toOrderDetailDto(Order o, boolean includeStaffNotes) {
        List<CheckoutOrderDtos.OrderItemDto> items = o.getItems().stream()
                .map(i -> CheckoutOrderDtos.OrderItemDto.builder()
                        .id(i.getId())
                        .itemType(i.getItemType())
                        .skuId(i.getSkuId())
                        .kitId(i.getKitId())
                        .skuCode(i.getSkuCode())
                        .productTitle(i.getProductTitle())
                        .brandName(i.getBrandName())
                        .variantLabel(i.getVariantLabel())
                        .optionsSnapshotJson("KIT".equals(i.getItemType()) ? null : i.getOptionsSnapshotJson())
                        .kitCompositionJson(i.getKitCompositionJson())
                        .unitPriceLkr(mapper.money(i.getUnitPriceLkr()))
                        .quantity(i.getQuantity())
                        .lineTotalLkr(mapper.money(i.getLineTotalLkr()))
                        .allocatedQuantity(i.getAllocatedQuantity())
                        .cancelledQuantity(i.getCancelledQuantity())
                        .returnedQuantity(i.getReturnedQuantity())
                        .build())
                .toList();

        List<CheckoutOrderDtos.OrderPaymentDto> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(o.getId())
                .stream().map(mapper::toPaymentDto).toList();
        List<CheckoutOrderDtos.OrderRefundDto> refunds = refundRepository.findByOrderIdOrderByCreatedAtDesc(o.getId())
                .stream().map(mapper::toRefundDto).toList();

        List<CheckoutOrderDtos.ParcelDto> parcels = o.getParcels().stream()
                .map(p -> toParcelDto(p, includeStaffNotes))
                .toList();

        boolean cancellable = (o.getStatus() == OrderStatus.PLACED || o.getStatus() == OrderStatus.CONFIRMED)
                && allParcelsPending(o);
        boolean returnEligible = ReturnEligibility.allows(o.getStatus());

        return CheckoutOrderDtos.OrderDetailDto.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .customerId(o.getCustomer().getId())
                .customerName(o.getCustomer().getFullName())
                .customerMobile(o.getCustomer().getMobileNumber())
                .status(o.getStatus().name())
                .paymentStatus(o.getPaymentStatus().name())
                .paymentMethod(o.getPaymentMethod().name())
                .currency(o.getCurrency())
                .subtotalLkr(mapper.money(o.getSubtotalLkr()))
                .shippingFeeLkr(mapper.money(o.getShippingFeeLkr()))
                .discountLkr(mapper.money(o.getDiscountLkr()))
                .totalLkr(mapper.money(o.getTotalLkr()))
                .deliveryRecipientName(o.getDeliveryRecipientName())
                .deliveryContactMobile(o.getDeliveryContactMobile())
                .deliveryAddressLine1(o.getDeliveryAddressLine1())
                .deliveryAddressLine2(o.getDeliveryAddressLine2())
                .deliveryCity(o.getDeliveryCity())
                .deliveryDistrict(o.getDeliveryDistrict())
                .deliveryPostalCode(o.getDeliveryPostalCode())
                .deliveryZoneName(o.getDeliveryZoneName())
                .deliveryNotes(o.getDeliveryNotes())
                .estimatedDeliveryDate(o.getEstimatedDeliveryDate() != null ? o.getEstimatedDeliveryDate().toString() : null)
                .placedAt(TimeUtil.formatColombo(o.getPlacedAt()))
                .confirmedAt(TimeUtil.formatColombo(o.getConfirmedAt()))
                .cancelledAt(TimeUtil.formatColombo(o.getCancelledAt()))
                .cancellationReason(o.getCancellationReason())
                .sourceBooklistId(o.getSourceBooklistId())
                .staffInternalNotes(includeStaffNotes ? o.getStaffInternalNotes() : null)
                .items(items)
                .payments(payments)
                .refunds(refunds)
                .parcels(parcels)
                .cancellable(cancellable)
                .returnEligible(returnEligible)
                .build();
    }

    public CheckoutOrderDtos.ParcelDto toParcelDto(Parcel p, boolean includeStaffNotes) {
        List<CheckoutOrderDtos.ParcelItemDto> items = p.getItems().stream()
                .map(pi -> CheckoutOrderDtos.ParcelItemDto.builder()
                        .id(pi.getId())
                        .orderItemId(pi.getOrderItem().getId())
                        .skuCode(pi.getOrderItem().getSkuCode())
                        .productTitle(pi.getOrderItem().getProductTitle())
                        .brandName(pi.getOrderItem().getBrandName())
                        .variantLabel(pi.getOrderItem().getVariantLabel())
                        .quantity(pi.getQuantity())
                        .build())
                .toList();

        List<CheckoutOrderDtos.TrackingEventDto> events = p.getEvents().stream()
                .map(e -> {
                    CheckoutOrderDtos.TrackingEventDto dto = mapper.toTrackingEventDto(e);
                    if (!includeStaffNotes) {
                        dto.setStaffNote(null);
                    }
                    return dto;
                })
                .toList();

        return CheckoutOrderDtos.ParcelDto.builder()
                .id(p.getId())
                .parcelNumber(p.getParcelNumber())
                .orderNumber(p.getOrder().getOrderNumber())
                .status(p.getStatus().name())
                .courierName(p.getCourierName())
                .trackingReference(p.getTrackingReference())
                .packedBy(p.getPackedBy())
                .packedAt(TimeUtil.formatColombo(p.getPackedAt()))
                .handedOverAt(TimeUtil.formatColombo(p.getHandedOverAt()))
                .deliveredAt(TimeUtil.formatColombo(p.getDeliveredAt()))
                .proofSummary(p.getProofSummary())
                .failureReason(p.getFailureReason())
                .nextAction(p.getNextAction())
                .items(items)
                .events(events)
                .build();
    }

    private DeliveryZone resolveDeliveryZone(String district) {
        List<DeliveryZone> zones = deliveryZoneRepository.findByActiveTrueOrderByFeeLkrAsc();
        if (zones.isEmpty()) {
            throw ApiException.serviceUnavailable("NO_DELIVERY_ZONES", "No delivery zones are configured.");
        }
        if (district != null && !district.isBlank()) {
            String clean = district.trim().toLowerCase();
            for (DeliveryZone z : zones) {
                for (String d : mapper.splitCsv(z.getDistrictsCsv())) {
                    if (d.equalsIgnoreCase(clean)) {
                        return z;
                    }
                }
            }
        }
        return zones.get(zones.size() - 1);
    }

    private DeliveryAddressSnapshot resolveAddressSnapshot(Long customerId, CheckoutOrderDtos.CheckoutOrderRequest request) {
        if (request.getAddressId() != null) {
            CustomerAddress a = addressRepository.findByIdAndCustomerId(request.getAddressId(), customerId)
                    .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Selected address not found."));
            return new DeliveryAddressSnapshot(a.getRecipientName(), a.getContactMobile(),
                    a.getAddressLine1(), a.getAddressLine2(), a.getCity(), a.getDistrict(), a.getPostalCode());
        }
        AccountDtos.AddressRequest ar = request.getAddress();
        if (ar == null || ar.getAddressLine1() == null || ar.getCity() == null || ar.getDistrict() == null) {
            throw ApiException.badRequest("ADDRESS_REQUIRED", "Delivery address is required.");
        }
        return new DeliveryAddressSnapshot(
                ar.getRecipientName(),
                PhoneNumberUtil.normalizeSriLankaMobile(ar.getContactMobile()),
                ar.getAddressLine1().trim(),
                ar.getAddressLine2(),
                ar.getCity().trim(),
                ar.getDistrict().trim(),
                ar.getPostalCode()
        );
    }

    static boolean checkSharedStock(List<CheckoutOrderDtos.CheckoutQuoteLineDto> lines,
                                    Map<Long, Integer> stock) {
        Map<Long, Integer> demand = new LinkedHashMap<>();
        for (var line : lines) {
            if (line.getSkuId() != null) {
                addUnits(demand, line.getSkuId(), 1, line.getQuantity());
            } else {
                line.getComponentsPerKit().forEach((id, units) ->
                        addUnits(demand, id, units, line.getQuantity()));
            }
        }

        // Flag every affected line regardless of cart iteration order.
        demand.entrySet().removeIf(entry -> entry.getValue() <= stock.getOrDefault(entry.getKey(), 0));
        for (var line : lines) {
            if (!line.isAvailable()) continue;
            boolean shortfall = line.getSkuId() != null
                    ? demand.containsKey(line.getSkuId())
                    : line.getComponentsPerKit().keySet().stream().anyMatch(demand::containsKey);
            if (shortfall) {
                line.setAvailable(false);
                line.setAvailabilityNote("Insufficient stock across items. Reduce the combined quantity.");
            }
        }
        return !lines.isEmpty() && lines.stream().allMatch(CheckoutOrderDtos.CheckoutQuoteLineDto::isAvailable);
    }

    static int computeKitAvailability(Map<Long, Integer> components, Map<Long, Integer> stock) {
        if (components.isEmpty()) return 0;
        int available = Integer.MAX_VALUE;
        for (var line : components.entrySet()) {
            int units = stock.getOrDefault(line.getKey(), 0);
            available = Math.min(available, Math.max(0, units) / line.getValue());
        }
        return available;
    }

    static void addUnits(Map<Long, Integer> demand, Long skuId, int units, int count) {
        if (units <= 0 || count <= 0) throw invalidQuantity();
        try {
            demand.merge(skuId, Math.multiplyExact(units, count), Math::addExact);
        } catch (ArithmeticException overflow) {
            throw invalidQuantity();
        }
    }

    private static ApiException invalidQuantity() {
        return ApiException.conflict("INVALID_STOCK_QUANTITY", "Please check the quantities and refresh checkout.");
    }

    private ProductSku resolveKitItemSku(KitItem ki, Map<Long, Long> selections) {
        if (ki.isConfigurable() && selections != null && selections.containsKey(ki.getId())) {
            Long chosenId = selections.get(ki.getId());
            for (KitAlternativeOption alt : ki.getAlternatives()) {
                if (alt.getSku().getId().equals(chosenId)) {
                    return alt.getSku();
                }
            }
        }
        return ki.getDefaultSku();
    }

    private Map<Long, Long> parseSelections(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Collections.emptyMap();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String generateOrderNumber() {
        String date = LocalDate.now(TimeUtil.COLOMBO).format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "CK-" + date + "-" + suffix;
    }

    private record DeliveryAddressSnapshot(
            String recipientName,
            String contactMobile,
            String line1,
            String line2,
            String city,
            String district,
            String postalCode
    ) {
    }

    static boolean allParcelsPending(Order order) {
        return order.getParcels().stream().allMatch(parcel -> parcel.getStatus() == ParcelStatus.PENDING);
    }
}
