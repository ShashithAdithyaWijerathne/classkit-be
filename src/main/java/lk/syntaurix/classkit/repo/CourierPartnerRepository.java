package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.CourierPartner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourierPartnerRepository extends JpaRepository<CourierPartner, Long> {
    List<CourierPartner> findByActiveTrueOrderByNameAsc();
    Optional<CourierPartner> findByCode(String code);
}
