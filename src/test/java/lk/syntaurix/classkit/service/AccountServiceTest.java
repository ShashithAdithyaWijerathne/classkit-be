package lk.syntaurix.classkit.service;

import jakarta.validation.Validation;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.CustomerAddress;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.CustomerAddressRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    @Mock CustomerAddressRepository addresses;
    @Mock CustomerRepository customers;
    @InjectMocks AccountServiceImpl service;

    @Test
    void defaultAddressFlagMatchesFrontendContract() throws Exception {
        var json = new ObjectMapper();
        var request = json.readValue("{\"isDefault\":true}", AccountDtos.AddressRequest.class);
        assertTrue(request.isDefault());
        var response = json.valueToTree(AccountDtos.AddressDto.builder().isDefault(true).build());
        assertTrue(response.get("isDefault").asBoolean());
        assertFalse(response.has("default"), "Only the public isDefault field should be exposed");
    }

    @Test
    void removingDefaultPromotesRemainingAddress() {
        var original = CustomerAddress.builder().id(10L).isDefault(true).build();
        var remaining = CustomerAddress.builder().id(11L).isDefault(false).build();
        when(addresses.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(original));
        when(addresses.findByCustomerIdOrderByIsDefaultDescIdDesc(1L)).thenReturn(List.of(remaining));
        service.deleteAddress(1L, 10L);
        assertTrue(remaining.isDefault());
        verify(addresses).save(remaining);
        verify(addresses).delete(original);
    }

    @Test
    void removingLastAddressDoesNotRequireReplacement() {
        var original = CustomerAddress.builder().id(10L).isDefault(true).build();
        when(addresses.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(original));
        when(addresses.findByCustomerIdOrderByIsDefaultDescIdDesc(1L)).thenReturn(List.of());
        assertDoesNotThrow(() -> service.deleteAddress(1L, 10L));
        verify(addresses, never()).save(any());
    }

    @Test
    void addressBelongingToAnotherCustomerCannotBeRemoved() {
        when(addresses.findByIdAndCustomerId(10L, 2L)).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () -> service.deleteAddress(2L, 10L));
        verify(addresses, never()).delete(any());
    }

    @Test
    void whitespaceCannotBypassMinimumNameLength() {
        when(customers.findById(1L)).thenReturn(Optional.of(Customer.builder().id(1L).build()));
        assertThrows(ApiException.class, () -> service.updateProfile(1L,
                new AccountDtos.UpdateProfileRequest(" A ", "", "en")));
        verify(customers, never()).save(any());
    }

    @Test
    void profileRejectsInvalidEmailAndLanguageButAllowsOptionalEmail() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var invalid = new AccountDtos.UpdateProfileRequest("Test Customer", "invalid", "fr");
            assertEquals(2, validator.validate(invalid).size());
            assertTrue(validator.validate(new AccountDtos.UpdateProfileRequest("Test Customer", "", "si")).isEmpty());
        }
    }
}
