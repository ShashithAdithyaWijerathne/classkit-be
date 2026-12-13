package lk.syntaurix.classkit.service;

public interface AuditService {
    void record(String actorType, String actorId, String actorName, String action,
                String entityType, String entityId, String reason, String changedFields);
}
