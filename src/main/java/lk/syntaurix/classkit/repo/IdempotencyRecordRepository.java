package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {
    Optional<IdempotencyRecord> findByCallerScopeAndOperationAndRequestKey(String callerScope, String operation, String requestKey);
}
