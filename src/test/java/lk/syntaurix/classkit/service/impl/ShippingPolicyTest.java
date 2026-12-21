package lk.syntaurix.classkit.service.impl;

import java.math.BigDecimal;
import lk.syntaurix.classkit.entity.CheckoutQuote;
import lk.syntaurix.classkit.entity.DeliveryZone;
import lk.syntaurix.classkit.exceptions.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class ShippingPolicyTest {
    private final DeliveryZone zone = DeliveryZone.builder()
            .id(1L).feeLkr(new BigDecimal("350")).build();
    private final CheckoutQuote quote = CheckoutQuote.builder()
            .deliveryZoneId(1L).subtotalLkr(new BigDecimal("2000.00"))
            .shippingFeeLkr(new BigDecimal("350.00")).build();

    @Test
    void changedZoneRequiresReviewEvenAtSamePrice() {
        zone.setId(2L);
        ApiException error = assertThrows(ApiException.class, () -> ShippingPolicy.verify(quote, zone));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        assertEquals("QUOTE_SHIPPING_CHANGED", error.getCode());
    }

    @Test
    void numericScaleDoesNotInvalidateQuoteButChangedFeeDoes() {
        ShippingPolicy.verify(quote, zone);
        zone.setFeeLkr(new BigDecimal("400"));
        assertThrows(ApiException.class, () -> ShippingPolicy.verify(quote, zone));
    }

    @Test
    void freeShippingStartsAtThresholdAndIgnoresBaseFeeChanges() {
        zone.setFreeShippingThresholdLkr(new BigDecimal("2000.01"));
        ShippingPolicy.verify(quote, zone);
        zone.setFreeShippingThresholdLkr(new BigDecimal("2000"));
        assertThrows(ApiException.class, () -> ShippingPolicy.verify(quote, zone));
        quote.setShippingFeeLkr(BigDecimal.ZERO);
        zone.setFeeLkr(new BigDecimal("500"));
        ShippingPolicy.verify(quote, zone);
    }
}
