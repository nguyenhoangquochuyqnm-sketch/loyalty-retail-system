package vn.edu.uit.loyalty.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.JwtUtil;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;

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

    @Transactional(noRollbackFor = InvalidTokenException.class)
    public LoginResponseDTO verifyRefreshToken(String rawToken) {
        String tokenHash = this.hashToken(rawToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(tokenHash).orElseThrow(InvalidTokenException::new);

        if (refreshToken.isExpired()) throw new InvalidTokenException();

        int revokeResult = this.refreshTokenRepository.revokeIfActive(refreshToken.getId(), Instant.now());
        if (revokeResult == 0) // token is already used or revoked
        throw new InvalidTokenException();

        UserAccount user = refreshToken.getUser();
        if (user == null || !user.isActivated()) {
            throw new UserNotActivatedException("User account " + user.getEmail() + " is not active");
        }

        if (user.getStore() != null && user.getStore().getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE");
        }

        LoginResponseDTO dto = new LoginResponseDTO();
        dto.setAccessToken(this.jwtUtil.createAccessToken(user));
        dto.setRefreshToken(this.issueToken(user));
        dto.setRole(user.getRole());
        dto.setExpiresIn((int) this.jwtUtil.getTokenValidityInSeconds());
        return dto;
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
