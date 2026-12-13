package lk.syntaurix.classkit.exceptions;

import jakarta.validation.ConstraintViolationException;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<StandardResponse<Void>> handleApiException(ApiException ex) {
        HttpStatus status = ex.getStatus();
        StandardResponse<Void> body = StandardResponse.error(
                String.valueOf(status.value()),
                ex.getMessage(),
                ex.getCode(),
                ex.getDetails()
        );
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(status);
        if (ex.getRetryAfterSeconds() != null && ex.getRetryAfterSeconds() > 0) {
            builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()));
        }
        return builder.body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<StandardResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        List<StandardResponse.ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toDetail)
                .toList();
        return ResponseEntity.badRequest().body(StandardResponse.error(
                "400",
                "Please check the highlighted information.",
                "VALIDATION_ERROR",
                details
        ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<StandardResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        List<StandardResponse.ErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> StandardResponse.ErrorDetail.builder()
                        .field(v.getPropertyPath().toString())
                        .message(v.getMessage())
                        .build())
                .toList();
        return ResponseEntity.badRequest().body(StandardResponse.error(
                "400",
                "Please check the highlighted information.",
                "VALIDATION_ERROR",
                details
        ));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<StandardResponse<Void>> handleMalformedRequest(Exception ex) {
        return ResponseEntity.badRequest().body(StandardResponse.error(
                "400",
                "The request could not be read. Please check your input.",
                "BAD_REQUEST",
                null
        ));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<StandardResponse<Void>> handleMaxUpload(MaxUploadSizeExceededException ex) {
        return ResponseEntity.badRequest().body(StandardResponse.error(
                "400",
                "Uploaded file exceeds the maximum allowed size.",
                "FILE_TOO_LARGE",
                null
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<StandardResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(StandardResponse.error(
                "403",
                "You do not have permission to perform this action.",
                "FORBIDDEN",
                null
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<StandardResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unhandled exception during request processing", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(StandardResponse.error(
                "500",
                "An unexpected error occurred. Please try again later.",
                "INTERNAL_ERROR",
                null
        ));
    }

    private StandardResponse.ErrorDetail toDetail(FieldError err) {
        return StandardResponse.ErrorDetail.builder()
                .field(err.getField())
                .message(err.getDefaultMessage())
                .build();
    }
}
