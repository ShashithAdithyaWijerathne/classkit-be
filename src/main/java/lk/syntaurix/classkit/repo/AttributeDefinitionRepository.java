package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.AttributeDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttributeDefinitionRepository extends JpaRepository<AttributeDefinition, Long> {
    List<AttributeDefinition> findByCategoryIdOrderByDisplayOrderAscIdAsc(Long categoryId);
    Optional<AttributeDefinition> findByCategoryIdAndCode(Long categoryId, String code);
}
