package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE RefreshToken r SET r.revoked = true WHERE r.principalType = :type AND r.principalId = :id AND r.revoked = false")
    int revokeAllForPrincipal(@Param("type") String type, @Param("id") Long id);
}
