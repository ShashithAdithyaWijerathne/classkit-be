package lk.syntaurix.classkit.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParcelNoteLimitsTest {
    @Test
    void optionalNotesAcceptTheirColumnLimitAndRejectOverflow() {
        var limits = Map.of(
                "summaryEn", 300, "summarySi", 400, "staffNote", 400,
                "proofSummary", 300, "failureReason", 300, "nextAction", 300);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var type = AdminDtos.UpdateParcelStatusRequest.class;
            limits.forEach((field, limit) -> {
                String value = "ක".repeat(limit);
                assertTrue(validator.validateValue(type, field, null).isEmpty(), field);
                assertTrue(validator.validateValue(type, field, value).isEmpty(), field);
                assertEquals(1, validator.validateValue(type, field, value + "a").size(), field);
            });
        }
    }
}
