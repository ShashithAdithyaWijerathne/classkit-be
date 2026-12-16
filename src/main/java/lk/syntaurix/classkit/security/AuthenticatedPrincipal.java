package lk.syntaurix.classkit.security;

import java.util.Set;

public record AuthenticatedPrincipal(
        String principalType, // CUSTOMER or STAFF
        Long id,
        String subject,
        String displayName,
        Set<String> roles
) {
    public boolean isCustomer() {
        return "CUSTOMER".equals(principalType);
    }

    public boolean isStaff() {
        return "STAFF".equals(principalType);
    }

    public String callerScope() {
        return principalType + ":" + id;
    }
}
