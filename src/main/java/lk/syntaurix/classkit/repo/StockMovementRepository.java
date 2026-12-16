package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findByReferenceTypeAndReferenceId(String referenceType, String referenceId);

    Page<StockMovement> findBySkuIdOrderByCreatedAtDesc(Long skuId, Pageable pageable);
    Page<StockMovement> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
