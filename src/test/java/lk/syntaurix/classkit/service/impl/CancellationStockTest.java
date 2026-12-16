package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.entity.StockMovement;
import lk.syntaurix.classkit.enums.StockMovementType;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CancellationStockTest {
    @Mock StockMovementRepository movements;
    @Mock ProductSkuRepository skus;
    @InjectMocks CheckoutOrderServiceImpl checkout;

    private final ProductSku selected = ProductSku.builder().id(42L).reservedStock(9).build();
    private final OrderItem pack = OrderItem.builder().itemType("KIT").kitId(1L).quantity(2).build();
    private final Order order = Order.builder().orderNumber("TEST").items(List.of(pack)).build();

    private StockMovement reservation(int units) {
        return StockMovement.builder().sku(selected).movementType(StockMovementType.RESERVATION)
                .quantityDelta(units).build();
    }

    @Test
    void releasesOnlyTheSelectedUnitsAndPreservesOtherOrders() {
        when(movements.findByReferenceTypeAndReferenceId("ORDER", "TEST"))
                .thenReturn(List.of(reservation(4), reservation(2)));
        when(skus.findAllByIdInForUpdate(List.of(42L))).thenReturn(List.of(selected));
        checkout.releaseReservedStockForOrder(order, "Test", "Cancel");
        assertThat(selected.getReservedStock()).isEqualTo(3);
        assertThat(pack.getCancelledQuantity()).isEqualTo(2);
        verify(movements).save(argThat((StockMovement m) -> m.getSku() == selected
                && m.getMovementType() == StockMovementType.RELEASE && m.getQuantityDelta() == -6
                && "TEST".equals(m.getReferenceId())));
    }

    @Test
    void missingOrReleasedReservationsCannotConsumeOtherOrdersStock() {
        when(movements.findByReferenceTypeAndReferenceId("ORDER", "TEST"))
                .thenReturn(List.of()).thenReturn(List.of(reservation(2),
                        StockMovement.builder().movementType(StockMovementType.RELEASE).quantityDelta(-2).build()));
        reject();
        reject();
        verifyNoInteractions(skus);
    }

    @Test
    void insufficientReservedStockCannotPartiallyCancel() {
        when(movements.findByReferenceTypeAndReferenceId("ORDER", "TEST")).thenReturn(List.of(reservation(10)));
        when(skus.findAllByIdInForUpdate(List.of(42L))).thenReturn(List.of(selected));
        reject();
        assertThat(selected.getReservedStock()).isEqualTo(9);
    }

    private void reject() {
        assertThatThrownBy(() -> checkout.releaseReservedStockForOrder(order, "Test", "Cancel"))
                .isInstanceOf(ApiException.class);
        assertThat(pack.getCancelledQuantity()).isZero();
        verify(movements, never()).save(any(StockMovement.class));
    }
}
