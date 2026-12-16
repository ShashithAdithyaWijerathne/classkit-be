package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos.CheckoutQuoteLineDto;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.exceptions.ApiException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CheckoutLines {
    private CheckoutLines() {}

    private record Line(String type, Long sku, Long kit, int quantity, BigDecimal price,
                        Map<Long, Integer> components) {}

    static void verify(ObjectMapper mapper, String snapshot, List<OrderItem> items,
                       Map<OrderItem, Map<Long, Integer>> kitContents) {
        // Compare a multiset so database ordering is irrelevant and duplicates still count.
        Map<Line, Integer> remaining = new HashMap<>();
        try {
            CheckoutQuoteLineDto[] lines = mapper.readValue(snapshot, CheckoutQuoteLineDto[].class);
            if (lines == null || lines.length == 0) throw changed();
            for (var line : lines) {
                if (line == null || line.getUnitPriceLkr() == null) throw changed();
                // Older pack quotes lack a component snapshot and require a refresh.
                if ("KIT".equals(line.getItemType()) && line.getComponentsPerKit() == null) throw changed();
                var key = new Line(line.getItemType(), line.getSkuId(), line.getKitId(),
                        line.getQuantity(), new BigDecimal(line.getUnitPriceLkr()).stripTrailingZeros(),
                        line.getComponentsPerKit());
                remaining.merge(key, 1, Integer::sum);
            }
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            throw changed();
        }
        for (var item : items) {
            var key = new Line(item.getItemType(), item.getSkuId(), item.getKitId(),
                    item.getQuantity(), item.getUnitPriceLkr().stripTrailingZeros(), kitContents.get(item));
            Integer count = remaining.get(key);
            if (count == null) throw changed();
            if (count == 1) remaining.remove(key);
            else remaining.put(key, count - 1);
        }
        if (!remaining.isEmpty()) throw changed();
    }

    private static ApiException changed() {
        return ApiException.conflict("QUOTE_ITEMS_CHANGED",
                "Your items changed. Please review the updated checkout summary.");
    }
}
