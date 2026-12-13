package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.OtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, Long> {
    Optional<OtpChallenge> findByChallengeId(String challengeId);
    long countByMobileNumberAndCreatedAtAfter(String mobileNumber, Instant after);
    Optional<OtpChallenge> findTopByMobileNumberOrderByCreatedAtDesc(String mobileNumber);
}
