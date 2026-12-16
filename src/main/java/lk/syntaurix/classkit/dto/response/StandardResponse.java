package lk.syntaurix.classkit.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StandardResponse<T> {

    private static final ZoneId COLOMBO_ZONE = ZoneId.of("Asia/Colombo");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String statusCode;
    private String statusDescription;
    private String timestamp;
    private T payload;
    private PaginationMeta pagination;
    private ErrorBody errors;

    public static String nowTimestamp() {
        return ZonedDateTime.now(COLOMBO_ZONE).format(FORMATTER);
    }

    public static <T> StandardResponse<T> ok(String description, T payload) {
        return StandardResponse.<T>builder()
                .statusCode("200")
                .statusDescription(description)
                .timestamp(nowTimestamp())
                .payload(payload)
                .build();
    }

    public static <T> StandardResponse<T> ok(String description, T payload, PaginationMeta pagination) {
        return StandardResponse.<T>builder()
                .statusCode("200")
                .statusDescription(description)
                .timestamp(nowTimestamp())
                .payload(payload)
                .pagination(pagination)
                .build();
    }

    public static <T> StandardResponse<T> created(String description, T payload) {
        return StandardResponse.<T>builder()
                .statusCode("201")
                .statusDescription(description)
                .timestamp(nowTimestamp())
                .payload(payload)
                .build();
    }

    public static <T> StandardResponse<T> error(String statusCode, String description, String code, List<ErrorDetail> details) {
        return StandardResponse.<T>builder()
                .statusCode(statusCode)
                .statusDescription(description)
                .timestamp(nowTimestamp())
                .errors(ErrorBody.builder().code(code).details(details).build())
                .build();
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaginationMeta {
        private int pageNumber;
        private int pageSize;
        private long totalRecords;
        private int pageCount;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorBody {
        private String code;
        private List<ErrorDetail> details;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorDetail {
        private String field;
        private String message;
    }
}
