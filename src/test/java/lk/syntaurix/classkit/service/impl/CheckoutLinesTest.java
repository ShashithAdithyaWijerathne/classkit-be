package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.exceptions.ApiException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CheckoutLinesTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final String snapshot = """
            [{"itemType":"SKU","skuId":1,"quantity":2,"unitPriceLkr":"50.00"},
             {"itemType":"KIT","kitId":1,"componentsPerKit":{"7":2,"8":1},"quantity":1,"unitPriceLkr":"100.00"}]
            """;
    private final OrderItem sku = OrderItem.builder().itemType("SKU").skuId(1L)
            .quantity(2).unitPriceLkr(BigDecimal.valueOf(50)).build();
    private final OrderItem kit = OrderItem.builder().itemType("KIT").kitId(1L)
            .quantity(1).unitPriceLkr(BigDecimal.valueOf(100)).build();

    private final Map<OrderItem, Map<Long, Integer>> contents = Map.of(kit, Map.of(8L, 1, 7L, 2));

    @Test
    void rejectsPackSubstitutionsQuantityChangesAndLegacyQuotes() {
        rejects(snapshot.replace("\"7\":2", "\"9\":2"));
        rejects(snapshot.replace("\"7\":2", "\"7\":1"));
        rejects(snapshot.replace("\"componentsPerKit\":{\"7\":2,\"8\":1},", ""));
    }

    @Test
    void acceptsReorderedLinesAndEquivalentMoneyScales() {
        CheckoutLines.verify(mapper, snapshot, List.of(kit, sku), contents);
    }

    @Test
    void rejectsEqualSubtotalSubstitutionsAndDuplicates() {
        rejects(snapshot.replace("\"skuId\":1", "\"skuId\":2"));
        rejects(snapshot.replace("50.00", "55.00").replace("100.00", "90.00"));
        rejects(snapshot.replace("\"quantity\":2", "\"quantity\":1").replace("50.00", "100.00"));
        assertThatThrownBy(() -> CheckoutLines.verify(mapper, snapshot, List.of(sku, sku), contents))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsUnreadableOrIncompleteSnapshots() {
        rejects("{");
        rejects("[]");
        assertThatThrownBy(() -> CheckoutLines.verify(mapper, snapshot, List.of(kit), contents))
                .isInstanceOf(ApiException.class);
    }

    private void rejects(String json) {
        assertThatThrownBy(() -> CheckoutLines.verify(mapper, json, List.of(sku, kit), contents))
                .isInstanceOf(ApiException.class);
    }
}
