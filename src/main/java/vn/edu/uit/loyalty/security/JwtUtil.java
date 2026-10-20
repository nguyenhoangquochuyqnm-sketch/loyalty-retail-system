package vn.edu.uit.loyalty.security;

import static vn.edu.uit.loyalty.security.SecurityUtils.JWT_ALGORITHM;
import static vn.edu.uit.loyalty.security.SecurityUtils.MEMBER_ID_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.ROLE_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.STORE_ID_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.USER_ID_CLAIM;

import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.security.UserAccountDetailsService.UserAccountDetails;

/**
 * Utility class for JWT token operations.
 */
@Component
public class JwtUtil {

    private final JwtEncoder jwtEncoder;
    private final long tokenValidityInSeconds;

    public record AccessTokenClaims(Long userId, String jti, Instant expiresAt) {}

    public JwtUtil(
        JwtEncoder jwtEncoder,
        @Value("${jhipster.security.authentication.jwt.token-validity-in-seconds:0}") long tokenValidityInSeconds
    ) {
        this.jwtEncoder = jwtEncoder;
        this.tokenValidityInSeconds = tokenValidityInSeconds;
    }

    public long getTokenValidityInSeconds() {
        return this.tokenValidityInSeconds;
    }

    public String createAccessToken(Long userId, String email, Role role, Long memberId, Long storeId) {
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
            .id(UUID.randomUUID().toString())
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plus(this.tokenValidityInSeconds, ChronoUnit.SECONDS))
            .subject(email);

        if (userId != null) {
            builder.claim(USER_ID_CLAIM, userId);
        }
        if (memberId != null) {
            builder.claim(MEMBER_ID_CLAIM, memberId);
        }
        if (storeId != null) {
            builder.claim(STORE_ID_CLAIM, storeId);
        }
        if (role != null) {
            builder.claim(ROLE_CLAIM, role.name());
        }

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();

        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, builder.build())).getTokenValue();
    }

    public String createAccessToken(UserAccount userAccount) {
        if (userAccount == null) {
            return null;
        }
        Long memberId = userAccount.getMember() != null ? userAccount.getMember().getId() : null;
        Long storeId = userAccount.getStore() != null ? userAccount.getStore().getId() : null;
        return this.createAccessToken(userAccount.getId(), userAccount.getEmail(), userAccount.getRole(), memberId, storeId);
    }

    public String createAccessToken(UserAccountDetails userDetails) {
        if (userDetails == null) {
            return null;
        }
        return this.createAccessToken(
            userDetails.getId(),
            userDetails.getUsername(),
            userDetails.getRole(),
            userDetails.getMemberId(),
            userDetails.getStoreId()
        );
    }

    public Optional<AccessTokenClaims> parseAccessTokenLeniently(String rawHeaderOrToken, SecretKey secretKey) {
        if (rawHeaderOrToken == null || rawHeaderOrToken.isBlank()) {
            return Optional.empty();
        }
        String token = rawHeaderOrToken.startsWith("Bearer ") ? rawHeaderOrToken.substring(7) : rawHeaderOrToken.trim();

        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new MACVerifier(secretKey);

            // verify without checking expiration time
            if (!signedJWT.verify(verifier)) {
                return Optional.empty();
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Long userId = claims.getLongClaim(USER_ID_CLAIM);
            String jti = claims.getJWTID();
            Date exp = claims.getExpirationTime();
            Instant expiresAt = exp != null ? exp.toInstant() : null;

            return Optional.of(new AccessTokenClaims(userId, jti, expiresAt));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
