package vn.edu.uit.loyalty.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.JwtUtil;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@Service
@Transactional
public class RefreshTokenService {

    private static final Logger LOG = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long REFRESH_TOKEN_VALIDITY_DAYS = 7;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private TokenDenyListService tokenDenylistService;

    @Autowired
    private SecretKey jwtSecretKey;

    /**
     * 1. Issue: generates random token, stores SHA-256 hash, returns raw token to
     * client.
     */
    public String createRefreshToken(String email) {
        String rawToken = this.generateRandomToken();
        String tokenHash = this.hashToken(rawToken);

        UserAccount userAccount = this.userAccountRepository
            .findOneByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found"));

        RefreshToken refreshToken = RefreshToken.builder()
            .user(userAccount)
            .tokenHash(tokenHash)
            .expiresAt(Instant.now().plus(REFRESH_TOKEN_VALIDITY_DAYS, ChronoUnit.DAYS))
            .revokedAt(null)
            .build();
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Transactional(noRollbackFor = { InvalidTokenException.class, ResponseStatusException.class })
    public LoginResponseDTO verifyRefreshToken(String rawToken) {
        String tokenHash = this.hashToken(rawToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHashWithUser(tokenHash).orElseThrow(InvalidTokenException::new);

        if (refreshToken.isExpired()) throw new InvalidTokenException();

        int revokeResult = this.refreshTokenRepository.revokeIfActive(refreshToken.getId(), Instant.now());
        if (
            revokeResult == 0 // token is already used or revoked
        ) throw new InvalidTokenException();

        UserAccount user = refreshToken.getUser();
        if (user == null || !user.isActivated()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.ACCOUNT_LOCKED);
        }

        if (
            (user.getRole() == Role.CASHIER || user.getRole() == Role.STORE_MANAGER) &&
            (user.getStore() == null || user.getStore().getStatus() != StoreStatus.ACTIVE)
        ) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE);
        }

        LoginResponseDTO dto = new LoginResponseDTO();
        dto.setAccessToken(this.jwtUtil.createAccessToken(user));
        dto.setRefreshToken(this.issueToken(user));
        dto.setRole(user.getRole());
        dto.setExpiresIn((int) this.jwtUtil.getTokenValidityInSeconds());
        return dto;
    }

    @Transactional(noRollbackFor = { InvalidTokenException.class, ResponseStatusException.class })
    public void logout(String rawRefreshToken, Boolean allDevices, String authHeader) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        }

        String tokenHash = this.hashToken(rawRefreshToken);

        Optional<RefreshToken> tokenOpt = this.refreshTokenRepository.findByTokenHashWithUser(tokenHash);

        // IDEMPOTENT: unknown, expired or already revoked tokens return 204 without changes
        if (tokenOpt.isEmpty()) {
            return;
        }
        RefreshToken refreshToken = tokenOpt.orElseThrow();
        if (refreshToken.isExpired() || refreshToken.getRevokedAt() != null) {
            return;
        }

        UserAccount user = refreshToken.getUser();

        Optional<JwtUtil.AccessTokenClaims> claimsOpt = this.jwtUtil.parseAccessTokenLeniently(authHeader, jwtSecretKey);

        if (claimsOpt.isPresent()) {
            JwtUtil.AccessTokenClaims claims = claimsOpt.orElseThrow();

            // Check owner mismatch and record auditlog
            if (claims.userId() != null && !claims.userId().equals(user.getId())) {
                auditLogRepository.save(
                    new AuditLog()
                        .action("LOGOUT")
                        .reason("TOKEN_OWNER_MISMATCH")
                        .entityType("USER_ACCOUNT")
                        .entityId(user.getId())
                        .actor(user)
                        .createdAt(Instant.now())
                );
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "TOKEN_OWNER_MISMATCH");
            }
            // add access token into deny list
            if (claims.jti() != null && claims.expiresAt() != null) tokenDenylistService.denylistToken(claims.jti(), claims.expiresAt());
        }

        Instant now = Instant.now();
        if (allDevices != null && allDevices) {
            // revoke all refresh token of user
            this.refreshTokenRepository.revokeAllByUserId(user.getId(), now);
        } else {
            this.refreshTokenRepository.revokeIfActive(refreshToken.getId(), now);
        }

        auditLogRepository.save(
            new AuditLog()
                .action("LOGOUT")
                .reason(allDevices != null && allDevices ? "ALL_DEVICES" : "SINGLE_DEVICE")
                .entityType("USER_ACCOUNT")
                .entityId(user.getId())
                .actor(user)
                .createdAt(Instant.now())
        );
    }

    // ──────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────
    private String issueToken(UserAccount user) {
        String raw = this.generateRandomToken();
        this.refreshTokenRepository.save(
            RefreshToken.builder()
                .user(user)
                .tokenHash(this.hashToken(raw))
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_VALIDITY_DAYS, ChronoUnit.DAYS))
                .build()
        );
        return raw;
    }

    private String generateRandomToken() {
        byte[] bytes = new byte[32]; // 256 bits
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Runs daily at 2:00 AM to delete refresh tokens that have been
     * expired or revoked for more than 30 days.
     */
    @Scheduled(cron = "0 0 2 * * ?") // 2:00 AM every day
    @Transactional
    public void cleanupStaleTokens() {
        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        int deletedCount = refreshTokenRepository.deleteOldTokens(thirtyDaysAgo);
        LOG.info("Scheduled cleanup: purged {} expired/revoked refresh tokens older than 30 days", deletedCount);
    }
}
