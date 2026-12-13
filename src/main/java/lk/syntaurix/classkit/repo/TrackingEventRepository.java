package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.TrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {
    Optional<TrackingEvent> findByExternalEventId(String externalEventId);
}
