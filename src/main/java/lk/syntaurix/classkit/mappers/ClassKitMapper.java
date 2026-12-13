package lk.syntaurix.classkit.mappers;

import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.dto.AdminDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.entity.AttributeDefinition;
import lk.syntaurix.classkit.entity.AuditLog;
import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.CmsContent;
import lk.syntaurix.classkit.entity.CourierPartner;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.CustomerAddress;
import lk.syntaurix.classkit.entity.DeliveryZone;
import lk.syntaurix.classkit.entity.NotificationItem;
import lk.syntaurix.classkit.entity.OrderPayment;
import lk.syntaurix.classkit.entity.OrderRefund;
import lk.syntaurix.classkit.entity.StaffUser;
import lk.syntaurix.classkit.entity.StockMovement;
import lk.syntaurix.classkit.entity.TrackingEvent;
import lk.syntaurix.classkit.enums.StaffRole;
import lk.syntaurix.classkit.util.TimeUtil;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ClassKitMapper {

    AuthDtos.CustomerProfileDto toCustomerProfile(Customer customer);

    @Mapping(target = "roles", expression = "java(mapRoles(staff.getRoles()))")
    AuthDtos.StaffProfileDto toStaffProfile(StaffUser staff);

    @Mapping(target = "isDefault", source = "default")
    AccountDtos.AddressDto toAddressDto(CustomerAddress address);

    @Mapping(target = "attributes", ignore = true)
    CatalogDtos.CategoryDto toCategoryDto(Category category);

    CatalogDtos.BrandDto toBrandDto(Brand brand);

    @Mapping(target = "valueType", expression = "java(def.getValueType().name())")
    @Mapping(target = "allowedChoices", expression = "java(splitCsv(def.getAllowedChoicesCsv()))")
    AttributeDefinitionDtoMappingHelper toAttrHelper(AttributeDefinition def);

    default CatalogDtos.AttributeDefinitionDto toAttributeDto(AttributeDefinition def) {
        return CatalogDtos.AttributeDefinitionDto.builder()
                .id(def.getId())
                .code(def.getCode())
                .labelEn(def.getLabelEn())
                .labelSi(def.getLabelSi())
                .valueType(def.getValueType().name())
                .unit(def.getUnit())
                .allowedChoices(splitCsv(def.getAllowedChoicesCsv()))
                .displayOrder(def.getDisplayOrder())
                .requiredForVariant(def.isRequiredForVariant())
                .filterable(def.isFilterable())
                .build();
    }

    @Mapping(target = "contentType", expression = "java(c.getContentType().name())")
    @Mapping(target = "publishStatus", expression = "java(c.getPublishStatus().name())")
    CatalogDtos.CmsContentDto toCmsDto(CmsContent c);

    @Mapping(target = "districts", expression = "java(splitCsv(z.getDistrictsCsv()))")
    @Mapping(target = "feeLkr", expression = "java(money(z.getFeeLkr()))")
    @Mapping(target = "freeShippingThresholdLkr", expression = "java(money(z.getFreeShippingThresholdLkr()))")
    CatalogDtos.DeliveryZoneDto toDeliveryZoneDto(DeliveryZone z);

    CatalogDtos.CourierPartnerDto toCourierDto(CourierPartner c);

    @Mapping(target = "method", expression = "java(p.getMethod().name())")
    @Mapping(target = "status", expression = "java(p.getStatus().name())")
    @Mapping(target = "amountLkr", expression = "java(money(p.getAmountLkr()))")
    @Mapping(target = "collectedAt", expression = "java(formatTime(p.getCollectedAt()))")
    CheckoutOrderDtos.OrderPaymentDto toPaymentDto(OrderPayment p);

    @Mapping(target = "status", expression = "java(r.getStatus().name())")
    @Mapping(target = "method", expression = "java(r.getMethod().name())")
    @Mapping(target = "amountLkr", expression = "java(money(r.getAmountLkr()))")
    @Mapping(target = "processedAt", expression = "java(formatTime(r.getProcessedAt()))")
    CheckoutOrderDtos.OrderRefundDto toRefundDto(OrderRefund r);

    @Mapping(target = "status", expression = "java(e.getStatus().name())")
    @Mapping(target = "source", expression = "java(e.getSource().name())")
    @Mapping(target = "eventTime", expression = "java(formatTime(e.getEventTime()))")
    @Mapping(target = "receivedAt", expression = "java(formatTime(e.getReceivedAt()))")
    CheckoutOrderDtos.TrackingEventDto toTrackingEventDto(TrackingEvent e);

    @Mapping(target = "createdAt", expression = "java(formatTime(n.getCreatedAt()))")
    AccountDtos.NotificationDto toNotificationDto(NotificationItem n);

    @Mapping(target = "skuId", source = "sku.id")
    @Mapping(target = "skuCode", source = "sku.skuCode")
    @Mapping(target = "movementType", expression = "java(m.getMovementType().name())")
    @Mapping(target = "createdAt", expression = "java(formatTime(m.getCreatedAt()))")
    AdminDtos.StockMovementDto toStockMovementDto(StockMovement m);

    @Mapping(target = "createdAt", expression = "java(formatTime(a.getCreatedAt()))")
    AdminDtos.AuditLogDto toAuditLogDto(AuditLog a);

    default Set<String> mapRoles(Set<StaffRole> roles) {
        if (roles == null) return Collections.emptySet();
        return roles.stream().map(Enum::name).collect(Collectors.toSet());
    }

    default List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) return Collections.emptyList();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    default String money(BigDecimal value) {
        return value == null ? null : value.setScale(2).toPlainString();
    }

    default String formatTime(Instant instant) {
        return TimeUtil.formatColombo(instant);
    }

    record AttributeDefinitionDtoMappingHelper(Long id, String code, String valueType, List<String> allowedChoices) {
    }
}
