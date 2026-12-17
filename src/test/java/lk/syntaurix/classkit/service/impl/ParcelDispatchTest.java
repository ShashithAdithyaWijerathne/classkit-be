package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.*;
import lk.syntaurix.classkit.enums.ParcelStatus;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.StockMovementRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParcelDispatchTest {
    @Mock ProductSkuRepository skus;
    @Mock StockMovementRepository movements;
    @InjectMocks AdminServiceImpl service;

    private Parcel parcel() {
        var item = OrderItem.builder().itemType("SKU").skuId(9L).quantity(2).build();
        var line = ParcelItem.builder().orderItem(item).quantity(2).build();
        return Parcel.builder().parcelNumber("P1").items(List.of(line)).build();
    }

    @ParameterizedTest
    @EnumSource(value = ParcelStatus.class, names = {"IN_TRANSIT", "OUT_FOR_DELIVERY"})
    void directDispatchConsumesReservationExactlyOnce(ParcelStatus first) {
        var parcel = parcel();
        var sku = ProductSku.builder().id(9L).physicalStock(10).reservedStock(5).build();
        when(skus.findAllByIdInForUpdate(List.of(9L))).thenReturn(List.of(sku));

        service.accountForDispatch(parcel, ParcelStatus.PACKED, "staff");
        verifyNoInteractions(skus, movements);
        service.accountForDispatch(parcel, first, "staff");
        assertThat(parcel.isStockDeducted()).isTrue();
        assertThat(sku.getPhysicalStock()).isEqualTo(8);
        assertThat(sku.getReservedStock()).isEqualTo(3);

        service.accountForDispatch(parcel, first, "staff");
        service.accountForDispatch(parcel, ParcelStatus.DELIVERED, "staff");
        verify(skus).save(sku);
        verify(movements).save(any(StockMovement.class));
    }

    @ParameterizedTest
    @EnumSource(value = ParcelStatus.class, names = {"IN_TRANSIT", "OUT_FOR_DELIVERY"})
    void missingReservationBlocksDispatch(ParcelStatus first) {
        var parcel = parcel();
        var sku = ProductSku.builder().id(9L).physicalStock(10).reservedStock(1).build();
        when(skus.findAllByIdInForUpdate(List.of(9L))).thenReturn(List.of(sku));
        assertThatThrownBy(() -> service.accountForDispatch(parcel, first, "staff"))
                .isInstanceOf(ApiException.class);
        assertThat(parcel.isStockDeducted()).isFalse();
        verifyNoInteractions(movements);
    }
}
