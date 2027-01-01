package lk.syntaurix.classkit.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ParcelAllocationValidationTest {
    @Test
    void boundsCourierAndReferenceOnCreationAndStatusUpdates() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (var type : Arrays.asList(AdminDtos.CreateParcelRequest.class,
                    AdminDtos.UpdateParcelStatusRequest.class)) {
                for (String field : Arrays.asList("courierName", "trackingReference")) {
                    assertThat(validator.validateValue(type, field, null)).isEmpty();
                    assertThat(validator.validateValue(type, field, "A".repeat(100))).isEmpty();
                    assertThat(validator.validateValue(type, field, "A".repeat(101))).hasSize(1);
                }
            }
        }
    }

    @Test
    void checksEveryAllocationBeforePacking() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var valid = new AdminDtos.ParcelItemAllocation(1L, 1);
            var request = new AdminDtos.CreateParcelRequest();
            request.setItems(Arrays.asList(valid, new AdminDtos.ParcelItemAllocation(2L, 3)));
            assertThat(validator.validate(request)).isEmpty();

            for (var invalid : Arrays.asList(
                    new AdminDtos.ParcelItemAllocation(2L, -1),
                    new AdminDtos.ParcelItemAllocation(2L, 0),
                    new AdminDtos.ParcelItemAllocation(null, 1),
                    null)) {
                request.setItems(Arrays.asList(valid, invalid));
                assertThat(validator.validate(request)).hasSize(1);
            }
        }
    }
}
