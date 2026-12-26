package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.Product;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.AttributeDefinitionRepository;
import lk.syntaurix.classkit.repo.BrandRepository;
import lk.syntaurix.classkit.repo.CategoryRepository;
import lk.syntaurix.classkit.repo.CmsContentRepository;
import lk.syntaurix.classkit.repo.DeliveryZoneRepository;
import lk.syntaurix.classkit.repo.KitRepository;
import lk.syntaurix.classkit.repo.ProductRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.service.impl.CatalogServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CatalogServiceTest {

    private ProductRepository productRepository;
    private ProductSkuRepository skuRepository;
    private CatalogService service;
    private Brand brand;
    private Category category;

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        skuRepository = mock(ProductSkuRepository.class);
        ClassKitMapper mapper = mock(ClassKitMapper.class);
        when(mapper.money(any())).thenAnswer(invocation -> {
            BigDecimal value = invocation.getArgument(0);
            return value == null ? null : value.setScale(2).toPlainString();
        });
        service = new CatalogServiceImpl(
                mock(CategoryRepository.class), mock(BrandRepository.class),
                mock(AttributeDefinitionRepository.class), productRepository, skuRepository,
                mock(KitRepository.class), mock(CmsContentRepository.class),
                mock(DeliveryZoneRepository.class), mapper);
        brand = Brand.builder().id(10L).slug("classkit").name("ClassKit").build();
        category = Category.builder().id(20L).slug("books").nameEn("Books").nameSi("පොත්").build();
    }

    @Test
    void completeVariantAttributeMatchRestrictsProductsBeforePaging() {
        Product redA4 = product(1L, "red-a4");
        Product blueA4 = product(2L, "blue-a4");
        ProductSku red = sku(redA4, "RED", Map.of("size", "A4", "colour", "red"));
        ProductSku blue = sku(blueA4, "BLUE", Map.of("size", "A4", "colour", "blue"));
        when(skuRepository.findActiveByOption("size", "A4")).thenReturn(List.of(red, blue));
        when(productRepository.searchPublished(any(), any(), any(), eq(true), eq(List.of(2L)), any()))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(5);
                    return new PageImpl<>(List.of(blueA4), pageable, 1);
                });
        when(skuRepository.findByProductIdAndActiveTrueOrderByIdAsc(2L)).thenReturn(List.of(blue));

        LinkedHashMap<String, String> filters = new LinkedHashMap<>();
        filters.put("size", "A4");
        filters.put("colour", "blue");

        CatalogService.ProductPageResult result = service.searchProducts(
                null, null, null, filters,
                0, 12, "featured");

        assertThat(result.items()).extracting(CatalogDtos.ProductSummaryDto::getId).containsExactly(2L);
        assertThat(result.pagination().getTotalRecords()).isEqualTo(1);
        verify(productRepository).searchPublished(any(), any(), any(), eq(true), eq(List.of(2L)), any());
    }

    @Test
    void priceSortIsDelegatedToTheDatabaseBeforePaging() {
        Product affordable = product(3L, "affordable");
        ProductSku sku = sku(affordable, "AFF", Map.of("size", "A5"));
        when(productRepository.searchPublishedByPriceAsc(
                isNull(), isNull(), isNull(), eq(false), eq(List.of(-1L)), any()))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(5);
                    return new PageImpl<>(List.of(affordable), pageable, 1);
                });
        when(skuRepository.findByProductIdAndActiveTrueOrderByIdAsc(3L)).thenReturn(List.of(sku));

        CatalogService.ProductPageResult result = service.searchProducts(
                null, null, null, Map.of(), 0, 1, "priceAsc");

        assertThat(result.items()).extracting(CatalogDtos.ProductSummaryDto::getId).containsExactly(3L);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).searchPublishedByPriceAsc(
                isNull(), isNull(), isNull(), eq(false), eq(List.of(-1L)), pageable.capture());
        assertThat(pageable.getValue().getSort().isUnsorted()).isTrue();
        verify(productRepository, never()).searchPublished(any(), any(), any(), anyBoolean(), anyList(), any());
    }

    @Test
    void noMatchingVariantReturnsAccurateEmptyPaginationWithoutProductQuery() {
        when(skuRepository.findActiveByOption("size", "A3")).thenReturn(List.of());

        CatalogService.ProductPageResult result = service.searchProducts(
                null, null, null, Map.of("size", "A3"), 4, 25, "featured");

        assertThat(result.items()).isEmpty();
        assertThat(result.pagination().getPageNumber()).isEqualTo(4);
        assertThat(result.pagination().getPageSize()).isEqualTo(25);
        assertThat(result.pagination().getTotalRecords()).isZero();
        verifyNoInteractions(productRepository);
    }

    @Test
    void fullyReservedMatchingVariantCannotBorrowStockFromAnotherColour() {
        Product book = product(1L, "book");
        var red = sku(book, "RED", Map.of("colour", "red"));
        red.setReservedStock(5);
        when(skuRepository.findActiveByOption("colour", "red")).thenReturn(List.of(red));

        var result = service.searchProducts(null, null, null, Map.of("colour", "red"), 0, 10, "featured", true);
        assertThat(result.pagination().getTotalRecords()).isZero();
        verifyNoInteractions(productRepository);
    }

    @Test
    void unavailableBrandReturnsEmptyPricePage() {
        when(skuRepository.availableProductIds("atlas")).thenReturn(List.of());
        var result = service.searchProducts(null, null, "atlas", Map.of(), 0, 10, "priceAsc", true);
        verify(skuRepository).availableProductIds("atlas");
        assertThat(result.items()).isEmpty();
        verifyNoInteractions(productRepository);
    }

    private Product product(long id, String slug) {
        return Product.builder()
                .id(id).slug(slug).category(category)
                .titleEn(slug).titleSi(slug).published(true)
                .build();
    }

    private ProductSku sku(Product product, String code, Map<String, String> options) {
        return ProductSku.builder()
                .id(product.getId() * 100).product(product).brand(brand)
                .skuCode(code).combinationKey(code).variantLabel(code)
                .priceLkr(new BigDecimal("450.00")).physicalStock(5).active(true)
                .options(new LinkedHashMap<>(options))
                .build();
    }
}
