package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.enums.OrderStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReturnEligibilityTest {
    @Test
    void onlyOrdersWithDeliveredItemsQualify() {
        assertTrue(ReturnEligibility.allows(OrderStatus.DELIVERED));
        assertTrue(ReturnEligibility.allows(OrderStatus.PARTIALLY_DELIVERED));
        assertFalse(ReturnEligibility.allows(OrderStatus.CANCELLED));
        assertFalse(ReturnEligibility.allows(OrderStatus.DISPATCHED));
        assertFalse(ReturnEligibility.allows(OrderStatus.PLACED));
        assertFalse(ReturnEligibility.allows(null));
    }
}
