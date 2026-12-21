package lk.syntaurix.classkit.service.impl;

import java.util.List;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos.CheckoutQuoteLineDto;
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

    @Test
    void sharedPackStockFlagsOnlyAffectedLinesInEitherOrder() {
        for (boolean packFirst : List.of(true, false)) {
            var pack = CheckoutQuoteLineDto.builder().itemType("KIT").quantity(2)
                    .componentsPerKit(Map.of(7L, 2, 8L, 1)).available(true).build();
            var loose = CheckoutQuoteLineDto.builder().itemType("SKU").skuId(7L).quantity(1).available(true).build();
            var other = CheckoutQuoteLineDto.builder().itemType("SKU").skuId(9L).quantity(1).available(true).build();
            var lines = packFirst ? List.of(pack, loose, other) : List.of(loose, pack, other);
            assertThat(checkSharedStock(lines, Map.of(7L, 5, 8L, 2, 9L, 1))).isTrue();
            assertThat(checkSharedStock(lines, Map.of(7L, 4, 8L, 2, 9L, 1))).isFalse();
            assertThat(pack.isAvailable()).isFalse();
            assertThat(loose.isAvailable()).isFalse();
            assertThat(loose.getAvailabilityNote()).contains("combined quantity");
            assertThat(other.isAvailable()).isTrue();
        }
    }

    @Test
    void repeatedBooklistItemsShareStockAndExistingWarningsSurvive() {
        var first = CheckoutQuoteLineDto.builder().skuId(7L).quantity(2).available(true).build();
        var second = CheckoutQuoteLineDto.builder().skuId(7L).quantity(4).available(false)
                .availabilityNote("Only 3 available").build();
        assertThat(checkSharedStock(List.of(first, second), Map.of(7L, 3))).isFalse();
        assertThat(first.isAvailable()).isFalse();
        assertThat(second.getAvailabilityNote()).isEqualTo("Only 3 available");
    }
}
