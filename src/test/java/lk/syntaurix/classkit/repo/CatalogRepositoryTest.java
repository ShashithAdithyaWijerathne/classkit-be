package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.Product;
import lk.syntaurix.classkit.entity.ProductSku;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog;MODE=MariaDB;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CatalogRepositoryTest {

    @Autowired private CategoryRepository categoryRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductSkuRepository skuRepository;

    private Product affordable;
    private Product premium;

    @BeforeEach
    void setUp() {
        Category category = categoryRepository.save(Category.builder()
                .slug("exercise-books").nameEn("Exercise books").nameSi("අභ්‍යාස පොත්").build());
        Brand brand = brandRepository.save(Brand.builder().slug("classkit").name("ClassKit").build());

        affordable = productRepository.save(product(category, "affordable-book", "Affordable book"));
        premium = productRepository.save(product(category, "premium-book", "Premium book"));

        skuRepository.save(sku(affordable, brand, "AFF-A4-BLUE", "450.00", "A4", "Blue"));
        skuRepository.save(sku(premium, brand, "PRE-A5-RED", "1250.00", "A5", "Red"));
    }

    @Test
    void priceOrderingIsAppliedBeforeDatabasePagination() {
        var ascending = productRepository.searchPublishedByPriceAsc(
                null, null, null, false, List.of(-1L), PageRequest.of(0, 1));
        var descending = productRepository.searchPublishedByPriceDesc(
                null, null, null, false, List.of(-1L), PageRequest.of(0, 1));

        assertThat(ascending.getTotalElements()).isEqualTo(2);
        assertThat(ascending.getContent()).extracting(Product::getId).containsExactly(affordable.getId());
        assertThat(descending.getContent()).extracting(Product::getId).containsExactly(premium.getId());
    }

    @Test
    void optionLookupReturnsOnlyActiveSkusWithTheRequestedValue() {
        assertThat(skuRepository.findActiveByOption("size", "a4"))
                .extracting(ProductSku::getSkuCode)
                .containsExactly("AFF-A4-BLUE");
        assertThat(skuRepository.findActiveByOption("colour", "RED"))
                .extracting(ProductSku::getSkuCode)
                .containsExactly("PRE-A5-RED");
    }

    private Product product(Category category, String slug, String title) {
        return Product.builder()
                .slug(slug)
                .category(category)
                .titleEn(title)
                .titleSi(title)
                .published(true)
                .build();
    }

    private ProductSku sku(Product product, Brand brand, String code, String price, String size, String colour) {
        LinkedHashMap<String, String> options = new LinkedHashMap<>();
        options.put("size", size);
        options.put("colour", colour);
        return ProductSku.builder()
                .product(product)
                .brand(brand)
                .skuCode(code)
                .combinationKey(size + "-" + colour)
                .variantLabel(size + " / " + colour)
                .priceLkr(new BigDecimal(price))
                .physicalStock(10)
                .active(true)
                .options(options)
                .build();
    }
}
