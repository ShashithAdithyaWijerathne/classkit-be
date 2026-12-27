package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.entity.Cart;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.CartRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CustomPackTest {
    @Test
    void combinedDemandAboveStockFailsBeforeSaving() {
        var carts = mock(CartRepository.class);
        var products = mock(ProductSkuRepository.class);
        var service = new AccountServiceImpl(null, null, carts, products, null, null, null, null);
        when(carts.findByCustomerId(1L)).thenReturn(Optional.of(Cart.builder().build()));
        var sku = ProductSku.builder().id(2L).active(true).physicalStock(3).reservedStock(0).build();
        when(products.findById(2L)).thenReturn(Optional.of(sku));
        var line = new AccountDtos.CustomPackItem(2L, 2);
        var request = new AccountDtos.CustomPackRequest(List.of(line, line));

        assertThrows(ApiException.class, () -> service.addCustomPack(1L, request));
        verify(products, times(2)).findById(2L);
        verify(carts, never()).save(any(Cart.class));
    }
}
