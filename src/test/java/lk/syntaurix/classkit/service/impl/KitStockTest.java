package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.Kit;
import lk.syntaurix.classkit.entity.KitItem;
import lk.syntaurix.classkit.entity.ProductSku;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class KitStockTest {
    @Test
    void countUnitsAcrossSlotsBySkuId() {
        var kit = mock(Kit.class);
        var first = mock(KitItem.class);
        var second = mock(KitItem.class);
        when(kit.getItems()).thenReturn(List.of(first, second));
        when(first.getQuantity()).thenReturn(2);
        when(second.getQuantity()).thenReturn(1);
        when(first.getDefaultSku()).thenReturn(sku(1L));
        when(second.getDefaultSku()).thenReturn(sku(1L), sku(2L));

        assertEquals(1, AccountServiceImpl.computeKitStockForSelections(kit, Map.of()));
        assertEquals(2, AccountServiceImpl.computeKitStockForSelections(kit, Map.of()));
    }

    @Test
    void repeatedAddsRespectCapacityEvenWhenAdditionWouldOverflow() {
        assertEquals(2, AccountServiceImpl.checkedKitTotal(1, 1, 2));
        org.junit.jupiter.api.Assertions.assertThrows(lk.syntaurix.classkit.exceptions.ApiException.class,
                () -> AccountServiceImpl.checkedKitTotal(2, 1, 2));
        org.junit.jupiter.api.Assertions.assertThrows(lk.syntaurix.classkit.exceptions.ApiException.class,
                () -> AccountServiceImpl.checkedKitTotal(1, Integer.MAX_VALUE, 2));
    }

    private ProductSku sku(long id) {
        return ProductSku.builder().id(id).active(true).physicalStock(6).reservedStock(1).build();
    }
}
