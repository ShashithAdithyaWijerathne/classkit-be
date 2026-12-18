package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.exceptions.ApiException;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

import static lk.syntaurix.classkit.service.impl.CheckoutOrderServiceImpl.*;
import static org.assertj.core.api.Assertions.*;

class KitAvailabilityTest {
    @Test
    void twoSelectionsShareOneStockPool() {
        var demand = new HashMap<Long, Integer>();
        addUnits(demand, 7L, 2, 1);
        addUnits(demand, 7L, 3, 1);
        assertThat(computeKitAvailability(demand, Map.of(7L, 4))).isZero();
        assertThat(computeKitAvailability(demand, Map.of(7L, 10))).isEqualTo(2);
        addUnits(demand, 8L, 1, 1);
        assertThat(computeKitAvailability(demand, Map.of(7L, 10))).isZero();
        assertThat(computeKitAvailability(demand, Map.of(7L, 10, 8L, 1))).isOne();
    }

    @Test
    void reservationsCombinePacksAndLooseItemsWithoutWrapping() {
        var demand = new HashMap<Long, Integer>();
        addUnits(demand, 7L, 5, 2);
        addUnits(demand, 7L, 1, 1);
        assertThat(demand).containsEntry(7L, 11);
        assertThatThrownBy(() -> addUnits(demand, 7L, Integer.MAX_VALUE, 2)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> addUnits(demand, 7L, Integer.MAX_VALUE, 1)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> addUnits(demand, 7L, 0, 1)).isInstanceOf(ApiException.class);
        assertThat(demand).containsEntry(7L, 11);
    }
}
