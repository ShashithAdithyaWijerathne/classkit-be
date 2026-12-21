package lk.syntaurix.classkit.service.impl;

import java.util.Optional;
import lk.syntaurix.classkit.dto.BooklistSupportDtos.SupportCaseCreateRequest;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.OrderRepository;
import lk.syntaurix.classkit.repo.SupportCaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerSupportOwnershipTest {
    @Mock CustomerRepository customers;
    @Mock OrderRepository orders;
    @Mock SupportCaseRepository cases;
    @InjectMocks BooklistSupportServiceImpl service;

    @BeforeEach
    void customerExists() {
        when(customers.findById(7L)).thenReturn(Optional.of(mock(Customer.class)));
    }

    private void reject(String type, String number) {
        var request = new SupportCaseCreateRequest();
        request.setCaseType(type);
        request.setOrderNumber(number);
        request.setSubject("Delivery");
        request.setMessage("Please check");
        assertThrows(ApiException.class, () -> service.createCustomerSupportCase(7L, request));
        verifyNoInteractions(cases);
    }

    @Test
    void evenGeneralEnquiriesMustReferenceAnOwnedOrder() {
        reject("GENERAL", " CK-2 ");
        verify(orders).findByOrderNumberAndCustomerId("CK-2", 7L);
        verifyNoMoreInteractions(orders);
    }

    @Test
    void rejectReturnBeforeDelivery() {
        Order order = mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.DISPATCHED);
        when(orders.findByOrderNumberAndCustomerId("CK-1", 7L)).thenReturn(Optional.of(order));
        reject(" return ", "CK-1");
        verify(order).getStatus();
    }

    @Test
    void rejectInvalidRequestsBeforeOrderLookup() {
        reject("RETURN", " ");
        reject("CANCELLATION", null);
        reject("UNKNOWN", "CK-1");
        verifyNoInteractions(orders);
    }
}
