package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.syntaurix.classkit.dto.CatalogDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.ContactInquiry;
import lk.syntaurix.classkit.repo.ContactInquiryRepository;
import lk.syntaurix.classkit.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Public Catalogue & Content", description = "Storefront categories, brands, products, kits, CMS content, and delivery zones")
public class CatalogController {

    private final CatalogService catalogService;
    private final ContactInquiryRepository contactInquiryRepository;
    private final lk.syntaurix.classkit.repo.NewsletterSubscriberRepository newsletterSubscriberRepository;

    @GetMapping("/catalog/categories")
    @Operation(summary = "List active categories with attribute templates")
    public StandardResponse<List<CatalogDtos.CategoryDto>> listCategories() {
        return StandardResponse.ok("Categories retrieved successfully.", catalogService.listCategories());
    }

    @GetMapping("/catalog/brands")
    @Operation(summary = "List active brands")
    public StandardResponse<List<CatalogDtos.BrandDto>> listBrands() {
        return StandardResponse.ok("Brands retrieved successfully.", catalogService.listBrands());
    }

    @GetMapping("/catalog/products")
    @Operation(summary = "Search and filter published products")
    public StandardResponse<List<CatalogDtos.ProductSummaryDto>> searchProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "featured") String sort,
            @RequestParam Map<String, String> allParams) {
        Map<String, String> attrFilters = new LinkedHashMap<>();
        allParams.forEach((k, v) -> {
            if (k.startsWith("attr_") && v != null && !v.isBlank()) {
                attrFilters.put(k.substring(5), v.trim());
            }
        });
        CatalogService.ProductPageResult res = catalogService.searchProducts(q, category, brand, attrFilters, page, size, sort,
                Boolean.parseBoolean(allParams.get("inStock")));
        return StandardResponse.ok("Products retrieved successfully.", res.items(), res.pagination());
    }

    @GetMapping("/catalog/products/{slug}")
    @Operation(summary = "Get product detail with brands, option ordering, and SKUs")
    public StandardResponse<CatalogDtos.ProductDetailDto> getProduct(@PathVariable String slug) {
        return StandardResponse.ok("Product retrieved successfully.", catalogService.getProductBySlug(slug));
    }

    @GetMapping("/catalog/kits")
    @Operation(summary = "List published school kits")
    public StandardResponse<List<CatalogDtos.KitDto>> listKits() {
        return StandardResponse.ok("School kits retrieved successfully.", catalogService.listKits());
    }

    @GetMapping("/catalog/kits/{slug}")
    @Operation(summary = "Get school kit details and configurable alternatives")
    public StandardResponse<CatalogDtos.KitDto> getKit(@PathVariable String slug) {
        return StandardResponse.ok("School kit retrieved successfully.", catalogService.getKitBySlug(slug));
    }

    @GetMapping("/catalog/delivery-zones")
    @Operation(summary = "List active delivery zones and shipping rates")
    public StandardResponse<List<CatalogDtos.DeliveryZoneDto>> listDeliveryZones() {
        return StandardResponse.ok("Delivery zones retrieved successfully.", catalogService.listDeliveryZones());
    }

    @GetMapping("/content/published")
    @Operation(summary = "Get published storefront CMS content")
    public StandardResponse<List<CatalogDtos.CmsContentDto>> listContent(@RequestParam(required = false) String type) {
        return StandardResponse.ok("Content retrieved successfully.", catalogService.listPublishedContent(type));
    }

    @PostMapping("/catalog/contact")
    @Operation(summary = "Submit a public contact inquiry")
    public StandardResponse<ContactInquiry> submitContact(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String topic = body.getOrDefault("topic", "General inquiry").trim();
        String message = body.getOrDefault("message", "").trim();
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            throw lk.syntaurix.classkit.exceptions.ApiException.badRequest("CONTACT_INVALID", "Name, email, and message are required.");
        }
        String num = "CK-INQ-" + (1000 + (int) (Math.random() * 9000));
        ContactInquiry saved = contactInquiryRepository.save(ContactInquiry.builder()
                .inquiryNumber(num)
                .name(name)
                .email(email)
                .topic(topic.isBlank() ? "General inquiry" : topic)
                .message(message)
                .status("NEW")
                .build());
        return StandardResponse.created("Your message has been sent.", saved);
    }

    @PostMapping("/catalog/newsletter")
    @Operation(summary = "Subscribe an email to the ClassKit newsletter")
    public StandardResponse<Map<String, Object>> subscribeNewsletter(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim().toLowerCase();
        if (email.isBlank() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw lk.syntaurix.classkit.exceptions.ApiException.badRequest(
                    "INVALID_EMAIL", "Please enter a valid email address.");
        }
        var existing = newsletterSubscriberRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            return StandardResponse.ok("You're already subscribed!", Map.of(
                    "email", email,
                    "alreadySubscribed", true
            ));
        }
        newsletterSubscriberRepository.save(
                lk.syntaurix.classkit.entity.NewsletterSubscriber.builder()
                        .email(email)
                        .active(true)
                        .build()
        );
        return StandardResponse.created("Subscribed! Check your inbox for 10% off your first order.", Map.of(
                "email", email,
                "alreadySubscribed", false
        ));
    }
}
