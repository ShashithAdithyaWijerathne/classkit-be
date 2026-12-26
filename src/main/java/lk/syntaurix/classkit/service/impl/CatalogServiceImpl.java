package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.AttributeDefinition;
import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.Kit;
import lk.syntaurix.classkit.entity.KitAlternativeOption;
import lk.syntaurix.classkit.entity.KitItem;
import lk.syntaurix.classkit.entity.Product;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.enums.CmsContentType;
import lk.syntaurix.classkit.enums.ContentPublishStatus;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.AttributeDefinitionRepository;
import lk.syntaurix.classkit.repo.BrandRepository;
import lk.syntaurix.classkit.repo.CategoryRepository;
import lk.syntaurix.classkit.repo.CmsContentRepository;
import lk.syntaurix.classkit.repo.DeliveryZoneRepository;
import lk.syntaurix.classkit.repo.KitRepository;
import lk.syntaurix.classkit.repo.ProductRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final ProductRepository productRepository;
    private final ProductSkuRepository skuRepository;
    private final KitRepository kitRepository;
    private final CmsContentRepository cmsContentRepository;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final ClassKitMapper mapper;

    @Override
    public List<CatalogDtos.CategoryDto> listCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(cat -> {
                    CatalogDtos.CategoryDto dto = mapper.toCategoryDto(cat);
                    dto.setAttributes(attributeDefinitionRepository
                            .findByCategoryIdOrderByDisplayOrderAscIdAsc(cat.getId()).stream()
                            .map(mapper::toAttributeDto)
                            .toList());
                    return dto;
                })
                .toList();
    }

    @Override
    public List<CatalogDtos.BrandDto> listBrands() {
        return brandRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(mapper::toBrandDto)
                .toList();
    }

    @Override
    public ProductPageResult searchProducts(String q, String categorySlug, String brandSlug,
                                            Map<String, String> attributeFilters, int page, int size, String sort, boolean inStock) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        String cleanCat = (categorySlug == null || categorySlug.isBlank()) ? null : categorySlug.trim();
        String cleanBrand = (brandSlug == null || brandSlug.isBlank()) ? null : brandSlug.trim();

        Sort jpaSort = switch (sort == null ? "featured" : sort) {
            case "newest" -> Sort.by(Sort.Direction.DESC, "id");
            case "title" -> Sort.by(Sort.Direction.ASC, "titleEn");
            default -> Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.ASC, "id"));
        };

        Pageable pageable = PageRequest.of(safePage, safeSize, jpaSort);
        Pageable pricePageable = PageRequest.of(safePage, safeSize);
        boolean hasAttributes = attributeFilters != null && !attributeFilters.isEmpty();
        boolean restrictIds = hasAttributes || inStock;
        List<Long> matchingProductIds = hasAttributes
                ? findProductsMatchingAttributes(attributeFilters, inStock, cleanBrand)
                : inStock ? skuRepository.availableProductIds(cleanBrand) : List.of(-1L);

        if (restrictIds && matchingProductIds.isEmpty()) {
            return emptyProductPage(safePage, safeSize);
        }

        Page<Product> productPage = switch (sort == null ? "featured" : sort) {
            case "priceAsc" -> productRepository.searchPublishedByPriceAsc(
                    cleanQ, cleanCat, cleanBrand, restrictIds, matchingProductIds, pricePageable);
            case "priceDesc" -> productRepository.searchPublishedByPriceDesc(
                    cleanQ, cleanCat, cleanBrand, restrictIds, matchingProductIds, pricePageable);
            default -> productRepository.searchPublished(
                    cleanQ, cleanCat, cleanBrand, restrictIds, matchingProductIds, pageable);
        };

        List<CatalogDtos.ProductSummaryDto> summaries = new ArrayList<>();
        for (Product p : productPage.getContent()) {
            List<ProductSku> activeSkus = skuRepository.findByProductIdAndActiveTrueOrderByIdAsc(p.getId());
            summaries.add(toProductSummary(p, activeSkus));
        }

        StandardResponse.PaginationMeta pagination = StandardResponse.PaginationMeta.builder()
                .pageNumber(productPage.getNumber())
                .pageSize(productPage.getSize())
                .totalRecords(productPage.getTotalElements())
                .pageCount(productPage.getTotalPages())
                .build();

        return new ProductPageResult(summaries, pagination);
    }

    private List<Long> findProductsMatchingAttributes(Map<String, String> filters, boolean inStock, String brand) {
        Map.Entry<String, String> first = filters.entrySet().iterator().next();
        LinkedHashSet<Long> productIds = new LinkedHashSet<>();
        for (ProductSku sku : skuRepository.findActiveByOption(first.getKey(), first.getValue())) {
            if (inStock && (sku.getAvailableStock() == 0 ||
                    (brand != null && !brand.equals(sku.getBrand().getSlug())))) continue;
            if (matchesAttributes(sku, filters)) {
                productIds.add(sku.getProduct().getId());
            }
        }
        return new ArrayList<>(productIds);
    }

    private ProductPageResult emptyProductPage(int page, int size) {
        StandardResponse.PaginationMeta pagination = StandardResponse.PaginationMeta.builder()
                .pageNumber(page)
                .pageSize(size)
                .totalRecords(0)
                .pageCount(0)
                .build();
        return new ProductPageResult(List.of(), pagination);
    }

    @Override
    public CatalogDtos.ProductDetailDto getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .filter(Product::isPublished)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Product not found."));

        Category category = product.getCategory();
        List<AttributeDefinition> attrs = attributeDefinitionRepository
                .findByCategoryIdOrderByDisplayOrderAscIdAsc(category.getId());
        List<ProductSku> skus = skuRepository.findByProductIdAndActiveTrueOrderByIdAsc(product.getId());

        Map<Long, CatalogDtos.BrandDto> brandMap = new LinkedHashMap<>();
        for (ProductSku sku : skus) {
            Brand b = sku.getBrand();
            brandMap.putIfAbsent(b.getId(), mapper.toBrandDto(b));
        }

        CatalogDtos.CategoryDto catDto = mapper.toCategoryDto(category);
        List<CatalogDtos.AttributeDefinitionDto> attrDtos = attrs.stream().map(mapper::toAttributeDto).toList();
        catDto.setAttributes(attrDtos);

        return CatalogDtos.ProductDetailDto.builder()
                .id(product.getId())
                .slug(product.getSlug())
                .category(catDto)
                .titleEn(product.getTitleEn())
                .titleSi(product.getTitleSi())
                .descriptionEn(product.getDescriptionEn())
                .descriptionSi(product.getDescriptionSi())
                .specsEn(product.getSpecsEn())
                .specsSi(product.getSpecsSi())
                .primaryImageUrl(product.getPrimaryImageUrl())
                .galleryUrls(mapper.splitCsv(product.getGalleryUrlsCsv()))
                .featured(product.isFeatured())
                .published(product.isPublished())
                .brands(new ArrayList<>(brandMap.values()))
                .optionOrder(attrDtos)
                .skus(skus.stream().map(this::toSkuDto).toList())
                .build();
    }

    @Override
    public List<CatalogDtos.KitDto> listKits() {
        return kitRepository.findByPublishedTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(this::toKitDto)
                .toList();
    }

    @Override
    public CatalogDtos.KitDto getKitBySlug(String slug) {
        Kit kit = kitRepository.findBySlug(slug)
                .filter(Kit::isPublished)
                .orElseThrow(() -> ApiException.notFound("KIT_NOT_FOUND", "School kit not found."));
        return toKitDto(kit);
    }

    @Override
    public List<CatalogDtos.CmsContentDto> listPublishedContent(String type) {
        if (type == null || type.isBlank()) {
            return cmsContentRepository.findByPublishStatusOrderByContentTypeAscDisplayOrderAsc(ContentPublishStatus.PUBLISHED)
                    .stream().map(mapper::toCmsDto).toList();
        }
        try {
            CmsContentType contentType = CmsContentType.valueOf(type.trim().toUpperCase());
            return cmsContentRepository.findByContentTypeAndPublishStatusOrderByDisplayOrderAscIdAsc(
                            contentType, ContentPublishStatus.PUBLISHED)
                    .stream().map(mapper::toCmsDto).toList();
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("INVALID_CONTENT_TYPE", "Unsupported content type.");
        }
    }

    @Override
    public List<CatalogDtos.DeliveryZoneDto> listDeliveryZones() {
        return deliveryZoneRepository.findByActiveTrueOrderByFeeLkrAsc().stream()
                .map(mapper::toDeliveryZoneDto)
                .toList();
    }

    private boolean matchesAttributes(ProductSku sku, Map<String, String> filters) {
        for (Map.Entry<String, String> entry : filters.entrySet()) {
            String val = sku.getOptions().get(entry.getKey());
            if (val == null || !val.equalsIgnoreCase(entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    private CatalogDtos.ProductSummaryDto toProductSummary(Product p, List<ProductSku> skus) {
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        boolean inStock = false;
        List<String> brandNames = new ArrayList<>();
        for (ProductSku s : skus) {
            if (minPrice == null || s.getPriceLkr().compareTo(minPrice) < 0) minPrice = s.getPriceLkr();
            if (maxPrice == null || s.getPriceLkr().compareTo(maxPrice) > 0) maxPrice = s.getPriceLkr();
            if (s.getAvailableStock() > 0) inStock = true;
            if (!brandNames.contains(s.getBrand().getName())) {
                brandNames.add(s.getBrand().getName());
            }
        }
        return CatalogDtos.ProductSummaryDto.builder()
                .id(p.getId())
                .slug(p.getSlug())
                .categorySlug(p.getCategory().getSlug())
                .categoryNameEn(p.getCategory().getNameEn())
                .categoryNameSi(p.getCategory().getNameSi())
                .titleEn(p.getTitleEn())
                .titleSi(p.getTitleSi())
                .primaryImageUrl(p.getPrimaryImageUrl())
                .minPriceLkr(mapper.money(minPrice))
                .maxPriceLkr(mapper.money(maxPrice))
                .inStock(inStock)
                .featured(p.isFeatured())
                .published(p.isPublished())
                .brandNames(brandNames)
                .build();
    }

    public CatalogDtos.ProductSkuDto toSkuDto(ProductSku s) {
        return CatalogDtos.ProductSkuDto.builder()
                .id(s.getId())
                .skuCode(s.getSkuCode())
                .brandId(s.getBrand().getId())
                .brandSlug(s.getBrand().getSlug())
                .brandName(s.getBrand().getName())
                .variantLabel(s.getVariantLabel())
                .priceLkr(mapper.money(s.getPriceLkr()))
                .availableStock(s.getAvailableStock())
                .physicalStock(s.getPhysicalStock())
                .reservedStock(s.getReservedStock())
                .lowStockThreshold(s.getLowStockThreshold())
                .inStock(s.isActive() && s.getAvailableStock() > 0)
                .barcode(s.getBarcode())
                .imageUrl(s.getImageUrl() != null ? s.getImageUrl() : s.getProduct().getPrimaryImageUrl())
                .active(s.isActive())
                .options(new LinkedHashMap<>(s.getOptions()))
                .build();
    }

    public CatalogDtos.KitDto toKitDto(Kit kit) {
        List<CatalogDtos.KitItemDto> itemDtos = new ArrayList<>();
        int minKitStock = kit.getItems().isEmpty() ? 0 : Integer.MAX_VALUE;

        for (KitItem item : kit.getItems()) {
            int qty = Math.max(1, item.getQuantity());
            ProductSku defSku = item.getDefaultSku();
            int defAvailable = defSku.isActive() ? defSku.getAvailableStock() / qty : 0;

            int bestSlotStock = defAvailable;
            List<CatalogDtos.KitAlternativeDto> altDtos = new ArrayList<>();
            for (KitAlternativeOption alt : item.getAlternatives()) {
                ProductSku altSku = alt.getSku();
                int altAvail = altSku.isActive() ? altSku.getAvailableStock() / qty : 0;
                if (item.isConfigurable() && altAvail > bestSlotStock) {
                    bestSlotStock = altAvail;
                }
                altDtos.add(CatalogDtos.KitAlternativeDto.builder()
                        .id(alt.getId())
                        .skuId(altSku.getId())
                        .skuCode(altSku.getSkuCode())
                        .variantLabel(altSku.getVariantLabel())
                        .optionLabelEn(alt.getOptionLabelEn())
                        .optionLabelSi(alt.getOptionLabelSi())
                        .availableStock(altSku.getAvailableStock())
                        .active(altSku.isActive())
                        .build());
            }

            minKitStock = Math.min(minKitStock, bestSlotStock);
            itemDtos.add(CatalogDtos.KitItemDto.builder()
                    .id(item.getId())
                    .defaultSkuId(defSku.getId())
                    .defaultSkuCode(defSku.getSkuCode())
                    .defaultVariantLabel(defSku.getVariantLabel())
                    .slotLabelEn(item.getSlotLabelEn())
                    .slotLabelSi(item.getSlotLabelSi())
                    .quantity(item.getQuantity())
                    .defaultAvailableStock(defSku.getAvailableStock())
                    .configurable(item.isConfigurable())
                    .alternatives(altDtos)
                    .build());
        }

        if (minKitStock == Integer.MAX_VALUE) minKitStock = 0;

        return CatalogDtos.KitDto.builder()
                .id(kit.getId())
                .slug(kit.getSlug())
                .gradeCode(kit.getGradeCode())
                .titleEn(kit.getTitleEn())
                .titleSi(kit.getTitleSi())
                .descriptionEn(kit.getDescriptionEn())
                .descriptionSi(kit.getDescriptionSi())
                .priceLkr(mapper.money(kit.getPriceLkr()))
                .imageUrl(kit.getImageUrl())
                .displayOrder(kit.getDisplayOrder())
                .published(kit.isPublished())
                .availableStock(minKitStock)
                .inStock(kit.isPublished() && minKitStock > 0)
                .items(itemDtos)
                .build();
    }
}
