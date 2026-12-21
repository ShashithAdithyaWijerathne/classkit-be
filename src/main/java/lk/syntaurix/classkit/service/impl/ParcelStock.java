package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.entity.ParcelItem;
import lk.syntaurix.classkit.exceptions.ApiException;

import java.util.LinkedHashMap;
import java.util.Map;

final class ParcelStock {
    private ParcelStock() {}

    // KIT lines use the existing options column internally. Keep the display composition separate.
    static String snapshot(ObjectMapper mapper, Map<Long, Integer> components) {
        try {
            String json = mapper.writeValueAsString(components);
            if (components.isEmpty() || json.length() > 1000) throw conflict();
            return json;
        } catch (JsonProcessingException ex) {
            throw conflict();
        }
    }

    static Map<Long, Integer> quantities(ObjectMapper mapper, Iterable<ParcelItem> items) {
        Map<Long, Integer> totals = new LinkedHashMap<>();
        try {
            for (var line : items) {
                var item = line.getOrderItem();
                int units = line.getQuantity();
                if (units <= 0 || units > item.getQuantity()) throw conflict();
                if ("SKU".equals(item.getItemType()) && item.getSkuId() != null) {
                    totals.merge(item.getSkuId(), units, Math::addExact);
                } else if ("KIT".equals(item.getItemType()) && item.getOptionsSnapshotJson() != null) {
                    Map<Long, Integer> components = mapper.readValue(item.getOptionsSnapshotJson(),
                            new TypeReference<>() {});
                    if (components == null || components.isEmpty()) throw conflict();
                    components.forEach((id, count) -> {
                        if (id <= 0 || count == null || count <= 0) throw conflict();
                        totals.merge(id, Math.multiplyExact(count, units), Math::addExact);
                    });
                } else {
                    throw conflict();
                }
            }
        } catch (JsonProcessingException | ArithmeticException ex) {
            throw conflict();
        }
        if (totals.isEmpty()) throw conflict();
        return totals;
    }

    static ApiException conflict() {
        return ApiException.conflict("PARCEL_STOCK_CONFLICT",
                "Review the parcel contents and stock reservations before dispatch.");
    }
}
