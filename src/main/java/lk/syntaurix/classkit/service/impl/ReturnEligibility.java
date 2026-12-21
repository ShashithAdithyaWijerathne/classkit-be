package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.enums.OrderStatus;

final class ReturnEligibility {
    private ReturnEligibility() {}

    static boolean allows(OrderStatus status) {
        return status == OrderStatus.DELIVERED || status == OrderStatus.PARTIALLY_DELIVERED;
    }
}
