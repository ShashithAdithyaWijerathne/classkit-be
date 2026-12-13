package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.Kit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KitRepository extends JpaRepository<Kit, Long> {
    List<Kit> findByPublishedTrueOrderByDisplayOrderAscIdAsc();
    List<Kit> findAllByOrderByDisplayOrderAscIdAsc();
    Optional<Kit> findBySlug(String slug);
}
