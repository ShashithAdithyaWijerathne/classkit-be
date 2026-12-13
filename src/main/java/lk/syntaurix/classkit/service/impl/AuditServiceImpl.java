package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.AuditLog;
import lk.syntaurix.classkit.repo.AuditLogRepository;
import lk.syntaurix.classkit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(String actorType, String actorId, String actorName, String action,
                       String entityType, String entityId, String reason, String changedFields) {
        AuditLog entry = AuditLog.builder()
                .actorType(actorType)
                .actorId(actorId)
                .actorName(actorName)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .reason(reason)
                .changedFields(changedFields)
                .build();
        auditLogRepository.save(entry);
    }
}
