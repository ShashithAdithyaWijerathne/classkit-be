package lk.syntaurix.classkit.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lk.syntaurix.classkit.config.AppProperties;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class JwtService {

    private final AppProperties appProperties;
    private final SecretKey signingKey;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
        byte[] keyBytes = appProperties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(AuthenticatedPrincipal principal) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(appProperties.getSecurity().getAccessTokenTtlMinutes() * 60L);
        return Jwts.builder()
                .subject(principal.subject())
                .claim("pid", principal.id())
                .claim("ptype", principal.principalType())
                .claim("name", principal.displayName())
                .claim("roles", principal.roles())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public AuthenticatedPrincipal parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String ptype = claims.get("ptype", String.class);
        Long pid = claims.get("pid", Number.class).longValue();
        String name = claims.get("name", String.class);
        Object rawRoles = claims.get("roles");
        Set<String> roles = new LinkedHashSet<>();
        if (rawRoles instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null) {
                    roles.add(item.toString());
                }
            }
        }
        return new AuthenticatedPrincipal(ptype, pid, claims.getSubject(), name, roles);
    }
}
