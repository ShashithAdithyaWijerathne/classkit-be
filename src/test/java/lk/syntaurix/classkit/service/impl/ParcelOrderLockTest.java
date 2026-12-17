package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParcelOrderLockTest {
    @Mock OrderRepository orders;
    @InjectMocks AdminServiceImpl service;

    @Test
    void rejectsPackingAfterCancellationBeforeReadingAllocations() {
        when(orders.findLockedByOrderNumber("CK-1")).thenReturn(
                Optional.of(Order.builder().status(OrderStatus.CANCELLED).build()));
        assertThatThrownBy(() -> service.createParcel("CK-1", null, null))
                .isInstanceOf(ApiException.class).hasMessageContaining("cancelled");
    }

    @Test
    void dispatchUsesLockedParentAndRejectsCancellation() {
        Order order = Order.builder().status(OrderStatus.PLACED).build();
        when(orders.findLockedByParcelId(7L)).thenReturn(Optional.of(order));
        assertThat(service.lockActiveParcelOrder(7L)).isSameAs(order);
        order.setStatus(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> service.lockActiveParcelOrder(7L))
                .isInstanceOf(ApiException.class).hasMessageContaining("cancelled");
    }
}
