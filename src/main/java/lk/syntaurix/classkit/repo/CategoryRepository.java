package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByActiveTrueOrderByDisplayOrderAscIdAsc();
    List<Category> findAllByOrderByDisplayOrderAscIdAsc();
    Optional<Category> findBySlug(String slug);
}
