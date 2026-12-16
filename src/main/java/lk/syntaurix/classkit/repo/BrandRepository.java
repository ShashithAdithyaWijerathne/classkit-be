package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    List<Brand> findByActiveTrueOrderByNameAsc();
    List<Brand> findAllByOrderByNameAsc();
    Optional<Brand> findBySlug(String slug);
}
