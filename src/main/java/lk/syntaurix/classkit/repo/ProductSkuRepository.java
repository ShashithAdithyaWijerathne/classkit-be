package lk.syntaurix.classkit.repo;

import jakarta.persistence.LockModeType;
import lk.syntaurix.classkit.entity.ProductSku;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductSkuRepository extends JpaRepository<ProductSku, Long> {
    @Query("""
            SELECT DISTINCT s.product.id FROM ProductSku s
            WHERE s.product.published = true AND s.active = true
              AND s.physicalStock > s.reservedStock
              AND (:brand IS NULL OR s.brand.slug = :brand)
            """)
    List<Long> availableProductIds(@Param("brand") String brand);

    List<ProductSku> findByProductIdOrderByIdAsc(Long productId);
    List<ProductSku> findByProductIdAndActiveTrueOrderByIdAsc(Long productId);
    Optional<ProductSku> findBySkuCode(String skuCode);
    Optional<ProductSku> findByProductIdAndCombinationKey(Long productId, String combinationKey);

    @Query("""
            SELECT DISTINCT s FROM ProductSku s JOIN s.options option
            WHERE s.active = true
              AND KEY(option) = :optionKey
              AND LOWER(VALUE(option)) = LOWER(:optionValue)
            """)
    List<ProductSku> findActiveByOption(
            @Param("optionKey") String optionKey,
            @Param("optionValue") String optionValue);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ProductSku s WHERE s.id IN :ids ORDER BY s.id ASC")
    List<ProductSku> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    @Query("SELECT s FROM ProductSku s WHERE s.active = true AND (s.physicalStock - s.reservedStock) <= s.lowStockThreshold")
    List<ProductSku> findLowStockSkus();

    @Query("""
            SELECT s FROM ProductSku s
            WHERE (:q IS NULL OR LOWER(s.skuCode) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(s.product.titleEn) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(s.brand.name) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:lowStockOnly = false OR (s.physicalStock - s.reservedStock) <= s.lowStockThreshold)
            """)
    Page<ProductSku> searchStock(@Param("q") String q, @Param("lowStockOnly") boolean lowStockOnly, Pageable pageable);

    @Query("SELECT COUNT(s) FROM ProductSku s WHERE s.active = true AND (s.physicalStock - s.reservedStock) <= s.lowStockThreshold")
    long countLowStockSkus();
}
