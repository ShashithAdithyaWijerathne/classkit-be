package lk.syntaurix.classkit.util;

import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.exceptions.ApiException;

import java.util.List;
import java.util.regex.Pattern;

public final class PhoneNumberUtil {

    private static final Pattern E164_LK = Pattern.compile("^\\+947[0-9]{8}$");

    private PhoneNumberUtil() {
    }

    public static String normalizeSriLankaMobile(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.badRequest("INVALID_MOBILE", "Please enter a valid Sri Lankan mobile number.",
                    List.of(StandardResponse.ErrorDetail.builder()
                            .field("mobileNumber")
                            .message("Mobile number is required.")
                            .build()));
        }

        String cleaned = raw.replaceAll("[\\s\\-()]+", "");
        if (cleaned.startsWith("0094")) {
            cleaned = "+94" + cleaned.substring(4);
        } else if (cleaned.startsWith("94") && cleaned.length() == 11) {
            cleaned = "+" + cleaned;
        } else if (cleaned.startsWith("0") && cleaned.length() == 10) {
            cleaned = "+94" + cleaned.substring(1);
        } else if (cleaned.length() == 9 && cleaned.startsWith("7")) {
            cleaned = "+94" + cleaned;
        }

        if (!E164_LK.matcher(cleaned).matches()) {
            throw ApiException.badRequest("INVALID_MOBILE", "Please enter a valid Sri Lankan mobile number (e.g. 077 123 4567).",
                    List.of(StandardResponse.ErrorDetail.builder()
                            .field("mobileNumber")
                            .message("Please enter a valid Sri Lankan mobile number.")
                            .build()));
        }
        return cleaned;
    }
}
