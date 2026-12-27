package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.Cart;
import lk.syntaurix.classkit.entity.CartItem;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.CustomerAddress;
import lk.syntaurix.classkit.entity.Kit;
import lk.syntaurix.classkit.entity.KitAlternativeOption;
import lk.syntaurix.classkit.entity.KitItem;
import lk.syntaurix.classkit.entity.NotificationItem;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.CartRepository;
import lk.syntaurix.classkit.repo.CustomerAddressRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.KitRepository;
import lk.syntaurix.classkit.repo.NotificationItemRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.service.AccountService;
import lk.syntaurix.classkit.util.PhoneNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final ProductSkuRepository skuRepository;
    private final KitRepository kitRepository;
    private final NotificationItemRepository notificationRepository;
    private final ClassKitMapper mapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.CustomerProfileDto getProfile(Long customerId) {
        return mapper.toCustomerProfile(requireCustomer(customerId));
    }

    @Override
    @Transactional
    public AuthDtos.CustomerProfileDto updateProfile(Long customerId, AccountDtos.UpdateProfileRequest request) {
        Customer customer = requireCustomer(customerId);
        String fullName = request.getFullName().trim();
        if (fullName.length() < 2) {
            throw ApiException.badRequest("INVALID_NAME", "Full name must contain at least two characters.");
        }
        customer.setFullName(fullName);
        customer.setEmail(request.getEmail() != null && !request.getEmail().isBlank() ? request.getEmail().trim() : null);
        if ("si".equalsIgnoreCase(request.getPreferredLanguage()) || "en".equalsIgnoreCase(request.getPreferredLanguage())) {
            customer.setPreferredLanguage(request.getPreferredLanguage().toLowerCase());
        }
        return mapper.toCustomerProfile(customerRepository.save(customer));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountDtos.AddressDto> listAddresses(Long customerId) {
        return addressRepository.findByCustomerIdOrderByIsDefaultDescIdDesc(customerId).stream()
                .map(mapper::toAddressDto)
                .toList();
    }

    @Override
    @Transactional
    public AccountDtos.AddressDto createAddress(Long customerId, AccountDtos.AddressRequest request) {
        Customer customer = requireCustomer(customerId);
        List<CustomerAddress> existing = addressRepository.findByCustomerIdOrderByIsDefaultDescIdDesc(customerId);
        boolean makeDefault = request.isDefault() || existing.isEmpty();
        if (makeDefault) {
            existing.forEach(a -> a.setDefault(false));
            addressRepository.saveAll(existing);
        }

        CustomerAddress address = CustomerAddress.builder()
                .customer(customer)
                .label(request.getLabel().trim())
                .recipientName(request.getRecipientName().trim())
                .contactMobile(PhoneNumberUtil.normalizeSriLankaMobile(request.getContactMobile()))
                .addressLine1(request.getAddressLine1().trim())
                .addressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null)
                .city(request.getCity().trim())
                .district(request.getDistrict().trim())
                .postalCode(request.getPostalCode() != null ? request.getPostalCode().trim() : null)
                .deliveryNotes(request.getDeliveryNotes() != null ? request.getDeliveryNotes().trim() : null)
                .isDefault(makeDefault)
                .build();
        return mapper.toAddressDto(addressRepository.save(address));
    }

    @Override
    @Transactional
    public AccountDtos.AddressDto updateAddress(Long customerId, Long addressId, AccountDtos.AddressRequest request) {
        CustomerAddress address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Address not found."));

        if (request.isDefault() && !address.isDefault()) {
            List<CustomerAddress> all = addressRepository.findByCustomerIdOrderByIsDefaultDescIdDesc(customerId);
            all.forEach(a -> a.setDefault(false));
            addressRepository.saveAll(all);
            address.setDefault(true);
        }

        address.setLabel(request.getLabel().trim());
        address.setRecipientName(request.getRecipientName().trim());
        address.setContactMobile(PhoneNumberUtil.normalizeSriLankaMobile(request.getContactMobile()));
        address.setAddressLine1(request.getAddressLine1().trim());
        address.setAddressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null);
        address.setCity(request.getCity().trim());
        address.setDistrict(request.getDistrict().trim());
        address.setPostalCode(request.getPostalCode() != null ? request.getPostalCode().trim() : null);
        address.setDeliveryNotes(request.getDeliveryNotes() != null ? request.getDeliveryNotes().trim() : null);

        return mapper.toAddressDto(addressRepository.save(address));
    }

    @Override
    @Transactional
    public void deleteAddress(Long customerId, Long addressId) {
        CustomerAddress address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Address not found."));
        addressRepository.delete(address);
        if (address.isDefault()) {
            // Keep checkout usable after the customer's default address is removed.
            addressRepository.findByCustomerIdOrderByIsDefaultDescIdDesc(customerId).stream()
                    .filter(a -> !a.getId().equals(addressId))
                    .findFirst()
                    .ifPresent(replacement -> {
                        replacement.setDefault(true);
                        addressRepository.save(replacement);
                    });
        }
    }

    @Override
    @Transactional
    public AccountDtos.AddressDto setDefaultAddress(Long customerId, Long addressId) {
        CustomerAddress target = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Address not found."));
        List<CustomerAddress> all = addressRepository.findByCustomerIdOrderByIsDefaultDescIdDesc(customerId);
        all.forEach(a -> a.setDefault(a.getId().equals(addressId)));
        addressRepository.saveAll(all);
        return mapper.toAddressDto(target);
    }

    @Override
    @Transactional
    public AccountDtos.CartDto getCart(Long customerId) {
        Cart cart = getOrCreateCart(customerId);
        return toCartDto(cart);
    }

    @Override
    @Transactional
    public AccountDtos.CartDto addCustomPack(Long customerId, AccountDtos.CustomPackRequest request) {
        Cart cart = getOrCreateCart(customerId);
        for (var line : request.items()) {
            var item = new AccountDtos.CartItemRequest();
            item.setSkuId(line.skuId());
            item.setQuantity(line.quantity());
            upsertCartItem(cart, item, false);
        }
        return toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public AccountDtos.CartDto addCartItem(Long customerId, AccountDtos.CartItemRequest request) {
        Cart cart = getOrCreateCart(customerId);
        upsertCartItem(cart, request, false);
        return toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public AccountDtos.CartDto updateCartItemQuantity(Long customerId, Long itemId, int quantity) {
        Cart cart = getOrCreateCart(customerId);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("CART_ITEM_NOT_FOUND", "Cart item not found."));

        if (quantity <= 0) {
            cart.getItems().remove(item);
        } else {
            validateStockForCartItem(item, quantity);
            item.setQuantity(quantity);
        }
        return toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public AccountDtos.CartDto removeCartItem(Long customerId, Long itemId) {
        Cart cart = getOrCreateCart(customerId);
        cart.getItems().removeIf(i -> i.getId().equals(itemId));
        return toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public AccountDtos.CartDto mergeGuestCart(Long customerId, AccountDtos.MergeCartRequest request) {
        Cart cart = getOrCreateCart(customerId);
        if (request != null && request.getItems() != null) {
            for (AccountDtos.CartItemRequest req : request.getItems()) {
                if (req.getQuantity() > 0) {
                    upsertCartItem(cart, req, true);
                }
            }
        }
        return toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationPageResult listNotifications(Long customerId, int page, int size) {
        Page<NotificationItem> result = notificationRepository.findByCustomerIdOrderByCreatedAtDesc(
                customerId, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        List<AccountDtos.NotificationDto> items = result.getContent().stream()
                .map(mapper::toNotificationDto)
                .toList();
        StandardResponse.PaginationMeta meta = StandardResponse.PaginationMeta.builder()
                .pageNumber(result.getNumber())
                .pageSize(result.getSize())
                .totalRecords(result.getTotalElements())
                .pageCount(result.getTotalPages())
                .build();
        return new NotificationPageResult(items, meta);
    }

    @Override
    @Transactional
    public void markNotificationRead(Long customerId, Long notificationId) {
        NotificationItem item = notificationRepository.findByIdAndCustomerId(notificationId, customerId)
                .orElseThrow(() -> ApiException.notFound("NOTIFICATION_NOT_FOUND", "Notification not found."));
        item.setRead(true);
        notificationRepository.save(item);
    }

    private void upsertCartItem(Cart cart, AccountDtos.CartItemRequest request, boolean mergeMode) {
        String type = "KIT".equalsIgnoreCase(request.getItemType()) ? "KIT" : "SKU";
        if ("SKU".equals(type)) {
            if (request.getSkuId() == null) {
                throw ApiException.badRequest("SKU_REQUIRED", "SKU ID is required.");
            }
            ProductSku sku = skuRepository.findById(request.getSkuId())
                    .filter(ProductSku::isActive)
                    .orElseThrow(() -> ApiException.badRequest("SKU_UNAVAILABLE", "Selected product option is unavailable."));

            Optional<CartItem> existing = cart.getItems().stream()
                    .filter(i -> "SKU".equals(i.getItemType()) && i.getSku() != null && i.getSku().getId().equals(sku.getId()))
                    .findFirst();

            if (existing.isPresent()) {
                CartItem item = existing.get();
                // On guest merge, avoid doubling overlapping quantities: keep max of guest vs account
                long newQty = mergeMode ? Math.max(item.getQuantity(), request.getQuantity())
                        : (long) item.getQuantity() + request.getQuantity();
                if (!mergeMode && sku.getAvailableStock() < newQty) {
                    throw ApiException.badRequest("INSUFFICIENT_STOCK",
                            "Only " + sku.getAvailableStock() + " unit(s) available for " + sku.getVariantLabel());
                }
                item.setQuantity((int) Math.min(newQty, Math.max(1, sku.getAvailableStock())));
            } else {
                if (!mergeMode && sku.getAvailableStock() < request.getQuantity()) {
                    throw ApiException.badRequest("INSUFFICIENT_STOCK",
                            "Only " + sku.getAvailableStock() + " unit(s) available for " + sku.getVariantLabel());
                }
                cart.getItems().add(CartItem.builder()
                        .cart(cart)
                        .itemType("SKU")
                        .sku(sku)
                        .quantity(request.getQuantity())
                        .build());
            }
        } else {
            if (request.getKitId() == null) {
                throw ApiException.badRequest("KIT_REQUIRED", "Kit ID is required.");
            }
            Kit kit = kitRepository.findById(request.getKitId())
                    .filter(Kit::isPublished)
                    .orElseThrow(() -> ApiException.badRequest("KIT_UNAVAILABLE", "Selected school kit is unavailable."));
            String selectionsJson = serializeSelections(request.getKitSelections());

            Optional<CartItem> existing = cart.getItems().stream()
                    .filter(i -> "KIT".equals(i.getItemType())
                            && i.getKit() != null && i.getKit().getId().equals(kit.getId())
                            && Objects.equals(i.getKitSelectionsJson(), selectionsJson))
                    .findFirst();

            if (existing.isPresent()) {
                CartItem item = existing.get();
                int total = mergeMode ? Math.max(item.getQuantity(), request.getQuantity())
                        : checkedKitTotal(item.getQuantity(), request.getQuantity(),
                                computeKitStockForSelections(kit, parseSelections(selectionsJson)));
                item.setQuantity(total);
            } else {
                CartItem newItem = CartItem.builder()
                        .cart(cart)
                        .itemType("KIT")
                        .kit(kit)
                        .kitSelectionsJson(selectionsJson)
                        .quantity(request.getQuantity())
                        .build();
                if (!mergeMode) {
                    validateStockForCartItem(newItem, request.getQuantity());
                }
                cart.getItems().add(newItem);
            }
        }
    }

    private void validateStockForCartItem(CartItem item, int requestedQty) {
        if ("SKU".equals(item.getItemType())) {
            ProductSku sku = item.getSku();
            if (sku == null || !sku.isActive() || sku.getAvailableStock() < requestedQty) {
                int avail = sku == null ? 0 : sku.getAvailableStock();
                throw ApiException.badRequest("INSUFFICIENT_STOCK", "Only " + avail + " unit(s) available.");
            }
        } else if (item.getKit() != null) {
            int kitAvail = computeKitStockForSelections(item.getKit(), parseSelections(item.getKitSelectionsJson()));
            if (kitAvail < requestedQty) {
                throw ApiException.badRequest("INSUFFICIENT_STOCK", "Only " + kitAvail + " kit(s) available with selected options.");
            }
        }
    }

    static int checkedKitTotal(int current, int added, int capacity) {
        long total = (long) current + added;
        if (total > capacity) {
            throw ApiException.badRequest("INSUFFICIENT_STOCK", "Only " + capacity + " kit(s) available with selected options.");
        }
        return (int) total;
    }

    static int computeKitStockForSelections(Kit kit, Map<Long, Long> selections) {
        if (kit.getItems().isEmpty()) return 0;
        Map<Long, Long> units = new LinkedHashMap<>();
        int minStock = Integer.MAX_VALUE;
        for (KitItem ki : kit.getItems()) {
            ProductSku chosen = resolveKitItemSku(ki, selections);
            if (!chosen.isActive()) return 0;
            int qty = Math.max(1, ki.getQuantity());
            long required = units.merge(chosen.getId(), (long) qty, Long::sum);
            minStock = Math.min(minStock, (int) (chosen.getAvailableStock() / required));
        }
        return minStock;
    }

    private static ProductSku resolveKitItemSku(KitItem ki, Map<Long, Long> selections) {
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

    private AccountDtos.CartDto toCartDto(Cart cart) {
        List<AccountDtos.CartLineDto> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQty = 0;
        boolean hasUnavailable = false;

        for (CartItem item : cart.getItems()) {
            if ("SKU".equals(item.getItemType()) && item.getSku() != null) {
                ProductSku s = item.getSku();
                BigDecimal lineTotal = s.getPriceLkr().multiply(BigDecimal.valueOf(item.getQuantity()));
                boolean inStock = s.isActive() && s.getAvailableStock() >= item.getQuantity();
                if (!inStock) hasUnavailable = true;
                subtotal = subtotal.add(lineTotal);
                totalQty += item.getQuantity();

                lines.add(AccountDtos.CartLineDto.builder()
                        .id(item.getId())
                        .itemType("SKU")
                        .skuId(s.getId())
                        .slug(s.getProduct().getSlug())
                        .skuCode(s.getSkuCode())
                        .titleEn(s.getProduct().getTitleEn())
                        .titleSi(s.getProduct().getTitleSi())
                        .brandName(s.getBrand().getName())
                        .variantLabel(s.getVariantLabel())
                        .imageUrl(s.getImageUrl() != null ? s.getImageUrl() : s.getProduct().getPrimaryImageUrl())
                        .unitPriceLkr(mapper.money(s.getPriceLkr()))
                        .quantity(item.getQuantity())
                        .lineTotalLkr(mapper.money(lineTotal))
                        .availableStock(s.getAvailableStock())
                        .inStock(inStock)
                        .build());
            } else if ("KIT".equals(item.getItemType()) && item.getKit() != null) {
                Kit k = item.getKit();
                Map<Long, Long> selections = parseSelections(item.getKitSelectionsJson());
                int avail = computeKitStockForSelections(k, selections);
                boolean inStock = k.isPublished() && avail >= item.getQuantity();
                if (!inStock) hasUnavailable = true;
                BigDecimal lineTotal = k.getPriceLkr().multiply(BigDecimal.valueOf(item.getQuantity()));
                subtotal = subtotal.add(lineTotal);
                totalQty += item.getQuantity();

                List<String> summaryLines = k.getItems().stream()
                        .map(ki -> {
                            ProductSku chosen = resolveKitItemSku(ki, selections);
                            return ki.getQuantity() + "x " + chosen.getProduct().getTitleEn() + " (" + chosen.getVariantLabel() + ")";
                        })
                        .toList();

                lines.add(AccountDtos.CartLineDto.builder()
                        .id(item.getId())
                        .itemType("KIT")
                        .kitId(k.getId())
                        .slug(k.getSlug())
                        .skuCode(k.getGradeCode())
                        .titleEn(k.getTitleEn())
                        .titleSi(k.getTitleSi())
                        .brandName("ClassKit Bundle")
                        .variantLabel(k.getGradeCode())
                        .imageUrl(k.getImageUrl())
                        .unitPriceLkr(mapper.money(k.getPriceLkr()))
                        .quantity(item.getQuantity())
                        .lineTotalLkr(mapper.money(lineTotal))
                        .availableStock(avail)
                        .inStock(inStock)
                        .kitSelections(selections)
                        .kitSummaryLines(summaryLines)
                        .build());
            }
        }

        return AccountDtos.CartDto.builder()
                .items(lines)
                .totalQuantity(totalQty)
                .subtotalLkr(mapper.money(subtotal))
                .currency("LKR")
                .hasUnavailableItems(hasUnavailable)
                .build();
    }

    private Cart getOrCreateCart(Long customerId) {
        return cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> cartRepository.save(Cart.builder()
                        .customer(requireCustomer(customerId))
                        .build()));
    }

    private Customer requireCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));
    }

    private String serializeSelections(Map<Long, Long> selections) {
        if (selections == null || selections.isEmpty()) return "{}";
        try {
            return objectMapper.writeValueAsString(new TreeMap<>(selections));
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private Map<Long, Long> parseSelections(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return new LinkedHashMap<>();
        }
    }
}
