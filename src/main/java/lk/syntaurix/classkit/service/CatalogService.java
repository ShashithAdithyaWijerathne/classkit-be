package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;

import java.util.List;
import java.util.Map;

public interface CatalogService {
    List<CatalogDtos.CategoryDto> listCategories();
    List<CatalogDtos.BrandDto> listBrands();
    ProductPageResult searchProducts(String q, String categorySlug, String brandSlug,
                                     Map<String, String> attributeFilters, int page, int size, String sort);
    CatalogDtos.ProductDetailDto getProductBySlug(String slug);
    List<CatalogDtos.KitDto> listKits();
    CatalogDtos.KitDto getKitBySlug(String slug);
    List<CatalogDtos.CmsContentDto> listPublishedContent(String type);
    List<CatalogDtos.DeliveryZoneDto> listDeliveryZones();

    record ProductPageResult(List<CatalogDtos.ProductSummaryDto> items, StandardResponse.PaginationMeta pagination) {}
}
