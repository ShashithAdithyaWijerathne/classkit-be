package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.enums.ParcelStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParcelPrivacyTest {
    @Test
    void staffDisplayNameIsOnlyVisibleInTheStaffView() {
        var service = mock(CheckoutOrderServiceImpl.class, CALLS_REAL_METHODS);
        var order = mock(Order.class);
        when(order.getOrderNumber()).thenReturn("TEST-1");
        var parcel = Parcel.builder().order(order).status(ParcelStatus.PACKED)
                .packedBy("Test operator").trackingReference("REF-1").build();

        var customer = service.toParcelDto(parcel, false);
        assertNull(customer.getPackedBy());
        assertEquals("REF-1", customer.getTrackingReference());
        assertEquals("PACKED", customer.getStatus());
        assertEquals("Test operator", service.toParcelDto(parcel, true).getPackedBy());
    }
}
