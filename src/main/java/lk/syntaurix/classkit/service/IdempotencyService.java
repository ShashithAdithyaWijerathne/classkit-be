package lk.syntaurix.classkit.service;

import java.util.function.Supplier;

public interface IdempotencyService {
    <T> T executeIdempotent(String callerScope, String operation, String requestKey,
                            Object requestPayload, int httpStatusOnCreate,
                            Class<T> responseClass, Supplier<T> action);
}
