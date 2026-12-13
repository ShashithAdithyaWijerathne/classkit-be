package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.entity.IdempotencyRecord;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.repo.IdempotencyRecordRepository;
import lk.syntaurix.classkit.service.IdempotencyService;
import lk.syntaurix.classkit.util.HashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyServiceImpl implements IdempotencyService {

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public <T> T executeIdempotent(String callerScope, String operation, String requestKey,
                                   Object requestPayload, int httpStatusOnCreate,
                                   Class<T> responseClass, Supplier<T> action) {
        if (requestKey == null || requestKey.isBlank()) {
            throw ApiException.badRequest("MISSING_REQUEST_ID",
                    "X-Request-ID header is required for this operation.");
        }

        String fingerprint = computeFingerprint(requestPayload);
        Optional<IdempotencyRecord> existing = repository.findByCallerScopeAndOperationAndRequestKey(
                callerScope, operation, requestKey.trim());

        if (existing.isPresent()) {
            IdempotencyRecord rec = existing.get();
            if (!rec.getRequestFingerprint().equals(fingerprint)) {
                throw ApiException.conflict("IDEMPOTENCY_CONFLICT",
                        "X-Request-ID was already used with a different request payload.");
            }
            try {
                return objectMapper.readValue(rec.getResponseJson(), responseClass);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to deserialize idempotent response", e);
            }
        }

        T result = action.get();
        try {
            String json = objectMapper.writeValueAsString(result);
            IdempotencyRecord saved = IdempotencyRecord.builder()
                    .callerScope(callerScope)
                    .operation(operation)
                    .requestKey(requestKey.trim())
                    .requestFingerprint(fingerprint)
                    .httpStatus(httpStatusOnCreate)
                    .responseJson(json)
                    .build();
            repository.save(saved);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize idempotent response", e);
        }
        return result;
    }

    private String computeFingerprint(Object payload) {
        try {
            String json = payload == null ? "" : objectMapper.writeValueAsString(payload);
            return HashUtil.sha256(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to fingerprint request", e);
        }
    }
}
