package lk.syntaurix.classkit.service.impl;

import java.util.List;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.enums.ParcelStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParcelCancellationEligibilityTest {
    @Test
    void aSinglePackingParcelBlocksTheEntireOrder() {
        Order order = mock(Order.class);
        Parcel pending = mock(Parcel.class);
        Parcel packing = mock(Parcel.class);
        when(pending.getStatus()).thenReturn(ParcelStatus.PENDING);
        when(packing.getStatus()).thenReturn(ParcelStatus.PACKING);
        when(order.getParcels()).thenReturn(List.of());
        assertTrue(CheckoutOrderServiceImpl.allParcelsPending(order));
        when(order.getParcels()).thenReturn(List.of(pending));
        assertTrue(CheckoutOrderServiceImpl.allParcelsPending(order));
        when(order.getParcels()).thenReturn(List.of(pending, packing));
        assertFalse(CheckoutOrderServiceImpl.allParcelsPending(order));
    }
}
