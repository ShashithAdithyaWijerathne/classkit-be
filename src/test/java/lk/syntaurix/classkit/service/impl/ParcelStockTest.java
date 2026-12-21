package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.entity.ParcelItem;
import lk.syntaurix.classkit.exceptions.ApiException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ParcelStockTest {
    private final ObjectMapper mapper = new ObjectMapper();

    private ParcelItem pack(String snapshot, int units) {
        var item = OrderItem.builder().itemType("KIT").kitId(7L).quantity(3)
                .optionsSnapshotJson(snapshot).build();
        return ParcelItem.builder().orderItem(item).quantity(units).build();
    }

    @Test
    void splitsSelectedVariantsAndCombinesLooseItems() {
        String json = ParcelStock.snapshot(mapper, Map.of(42L, 2, 9L, 1));
        var loose = OrderItem.builder().itemType("SKU").skuId(42L).quantity(1).build();
        var extra = ParcelItem.builder().orderItem(loose).quantity(1).build();
        assertThat(ParcelStock.quantities(mapper, List.of(pack(json, 2), extra)))
                .isEqualTo(Map.of(42L, 5, 9L, 2));
        assertThat(ParcelStock.quantities(mapper, List.of(pack(json, 1))))
                .isEqualTo(Map.of(42L, 2, 9L, 1));
    }

    @Test
    void blocksLegacyInvalidAndOverflowingPackLines() {
        for (String json : new String[]{null, "{}", "{", "{\"42\":0}", "{\"42\":2147483647}"}) {
            assertThatThrownBy(() -> ParcelStock.quantities(mapper, List.of(pack(json, 2))))
                    .isInstanceOf(ApiException.class);
        }
    }
}
