package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySlug(String slug);
    List<Product> findByPublishedTrueAndFeaturedTrueOrderByIdAsc();

    @Query("""
            SELECT DISTINCT p FROM Product p
            WHERE p.published = true
              AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
              AND (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.descriptionEn, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:brandSlug IS NULL OR EXISTS (
                   SELECT 1 FROM ProductSku s WHERE s.product = p AND s.active = true AND s.brand.slug = :brandSlug
              ))
              AND (:restrictIds = false OR p.id IN :productIds)
            """)
    Page<Product> searchPublished(
            @Param("q") String q,
            @Param("categorySlug") String categorySlug,
            @Param("brandSlug") String brandSlug,
            @Param("restrictIds") boolean restrictIds,
            @Param("productIds") List<Long> productIds,
            Pageable pageable);

    @Query(value = """
            SELECT p FROM Product p
            LEFT JOIN ProductSku priceSku ON priceSku.product = p AND priceSku.active = true
            WHERE p.published = true
              AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
              AND (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.descriptionEn, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:brandSlug IS NULL OR EXISTS (
                   SELECT 1 FROM ProductSku brandSku
                   WHERE brandSku.product = p AND brandSku.active = true AND brandSku.brand.slug = :brandSlug
              ))
              AND (:restrictIds = false OR p.id IN :productIds)
            GROUP BY p
            ORDER BY CASE WHEN MIN(priceSku.priceLkr) IS NULL THEN 1 ELSE 0 END ASC,
                     MIN(priceSku.priceLkr) ASC, p.id ASC
            """, countQuery = """
            SELECT COUNT(p) FROM Product p
            WHERE p.published = true
              AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
              AND (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.descriptionEn, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:brandSlug IS NULL OR EXISTS (
                   SELECT 1 FROM ProductSku brandSku
                   WHERE brandSku.product = p AND brandSku.active = true AND brandSku.brand.slug = :brandSlug
              ))
              AND (:restrictIds = false OR p.id IN :productIds)
            """)
    Page<Product> searchPublishedByPriceAsc(
            @Param("q") String q,
            @Param("categorySlug") String categorySlug,
            @Param("brandSlug") String brandSlug,
            @Param("restrictIds") boolean restrictIds,
            @Param("productIds") List<Long> productIds,
            Pageable pageable);

    @Query(value = """
            SELECT p FROM Product p
            LEFT JOIN ProductSku priceSku ON priceSku.product = p AND priceSku.active = true
            WHERE p.published = true
              AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
              AND (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.descriptionEn, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:brandSlug IS NULL OR EXISTS (
                   SELECT 1 FROM ProductSku brandSku
                   WHERE brandSku.product = p AND brandSku.active = true AND brandSku.brand.slug = :brandSlug
              ))
              AND (:restrictIds = false OR p.id IN :productIds)
            GROUP BY p
            ORDER BY CASE WHEN MIN(priceSku.priceLkr) IS NULL THEN 1 ELSE 0 END ASC,
                     MIN(priceSku.priceLkr) DESC, p.id ASC
            """, countQuery = """
            SELECT COUNT(p) FROM Product p
            WHERE p.published = true
              AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
              AND (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(p.descriptionEn, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:brandSlug IS NULL OR EXISTS (
                   SELECT 1 FROM ProductSku brandSku
                   WHERE brandSku.product = p AND brandSku.active = true AND brandSku.brand.slug = :brandSlug
              ))
              AND (:restrictIds = false OR p.id IN :productIds)
            """)
    Page<Product> searchPublishedByPriceDesc(
            @Param("q") String q,
            @Param("categorySlug") String categorySlug,
            @Param("brandSlug") String brandSlug,
            @Param("restrictIds") boolean restrictIds,
            @Param("productIds") List<Long> productIds,
            Pageable pageable);

    @Query("""
            SELECT p FROM Product p
            WHERE (:q IS NULL OR LOWER(p.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.titleSi) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Product> searchAll(@Param("q") String q, Pageable pageable);
}
