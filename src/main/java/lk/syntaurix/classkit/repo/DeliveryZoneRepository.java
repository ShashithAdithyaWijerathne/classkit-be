package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.DeliveryZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryZoneRepository extends JpaRepository<DeliveryZone, Long> {
    List<DeliveryZone> findByActiveTrueOrderByFeeLkrAsc();
    List<DeliveryZone> findAllByOrderByFeeLkrAsc();
    Optional<DeliveryZone> findByCode(String code);
}
