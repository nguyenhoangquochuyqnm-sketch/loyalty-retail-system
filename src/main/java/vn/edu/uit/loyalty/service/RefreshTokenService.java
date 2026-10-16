package vn.edu.uit.loyalty.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.service.dto.RefreshTokenDTO;
import vn.edu.uit.loyalty.service.mapper.RefreshTokenMapper;

@Service
@Transactional
public class RefreshTokenService {

    private static final Logger LOG = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long REFRESH_TOKEN_VALIDITY_DAYS = 7;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RefreshTokenMapper refreshTokenMapper;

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
     * 1. Issue: generates random token, stores SHA-256 hash, returns raw token to
     * client.
     */
    public String createRefreshToken(UserAccount user) {
        String rawToken = this.generateRandomToken();
        String tokenHash = this.hashToken(rawToken);
        RefreshToken refreshToken = RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .expiresAt(Instant.now().plus(REFRESH_TOKEN_VALIDITY_DAYS, ChronoUnit.DAYS))
            .revokedAt(null)
            .build();
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    public RefreshTokenDTO save(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to save RefreshToken : {}", refreshTokenDTO);
        RefreshToken refreshToken = refreshTokenMapper.toEntity(refreshTokenDTO);
        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshTokenMapper.toDto(refreshToken);
    }

    public RefreshTokenDTO update(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to update RefreshToken : {}", refreshTokenDTO);
        RefreshToken refreshToken = refreshTokenMapper.toEntity(refreshTokenDTO);
        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshTokenMapper.toDto(refreshToken);
    }

    public Optional<RefreshTokenDTO> partialUpdate(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to partially update RefreshToken : {}", refreshTokenDTO);

        return refreshTokenRepository
            .findById(refreshTokenDTO.getId())
            .map(existingRefreshToken -> {
                refreshTokenMapper.partialUpdate(existingRefreshToken, refreshTokenDTO);

                return existingRefreshToken;
            })
            .map(refreshTokenRepository::save)
            .map(refreshTokenMapper::toDto);
    }

    public List<RefreshTokenDTO> findAllWithEagerRelationships() {
        return refreshTokenRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(refreshTokenMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Transactional(readOnly = true)
    public Optional<RefreshTokenDTO> findOne(Long id) {
        LOG.debug("Request to get RefreshToken : {}", id);
        return refreshTokenRepository.findOneWithEagerRelationships(id).map(refreshTokenMapper::toDto);
    }

    public void delete(Long id) {
        LOG.debug("Request to delete RefreshToken : {}", id);
        refreshTokenRepository.deleteById(id);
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
