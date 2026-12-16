package lk.syntaurix.classkit.service.impl;

import java.math.BigDecimal;
import lk.syntaurix.classkit.entity.CheckoutQuote;
import lk.syntaurix.classkit.entity.DeliveryZone;
import lk.syntaurix.classkit.exceptions.ApiException;

final class ShippingPolicy {
    private ShippingPolicy() {}

    static BigDecimal fee(DeliveryZone zone, BigDecimal subtotal) {
        BigDecimal threshold = zone.getFreeShippingThresholdLkr();
        return threshold != null && subtotal.compareTo(threshold) >= 0
                ? BigDecimal.ZERO : zone.getFeeLkr();
    }

    static void verify(CheckoutQuote quote, DeliveryZone destination) {
        if (!destination.getId().equals(quote.getDeliveryZoneId())
                || fee(destination, quote.getSubtotalLkr()).compareTo(quote.getShippingFeeLkr()) != 0) {
            throw ApiException.conflict("QUOTE_SHIPPING_CHANGED",
                    "Delivery details changed. Please review the updated checkout summary.");
        }
    }
}
