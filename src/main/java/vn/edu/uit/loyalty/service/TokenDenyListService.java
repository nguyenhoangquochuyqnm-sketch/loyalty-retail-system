package vn.edu.uit.loyalty.service;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.TokenDenyList;
import vn.edu.uit.loyalty.repository.TokenDenyListRepository;

@Service
public class TokenDenyListService {

    @Autowired
    private TokenDenyListRepository tokenDenyListRepository;

    @Transactional
    public void denylistToken(String jti, Instant expiresAt) {
        if (jti == null || expiresAt == null || expiresAt.isBefore(Instant.now())) {
            return; // Already expired, no need to store
        }
        if (!tokenDenyListRepository.existsByJti(jti)) {
            tokenDenyListRepository.save(TokenDenyList.builder().jti(jti).expiresAt(expiresAt).createdAt(Instant.now()).build());
        }
    }

    @Transactional(readOnly = true)
    public boolean isDenylisted(String jti) {
        if (jti == null) return false;
        return tokenDenyListRepository.existsByJti(jti);
    }

    @Scheduled(cron = "0 0 3 * * ?") // EVERY DAY AT 3 AM
    public void cleanupExpiredTokens() {
        tokenDenyListRepository.deleteExpiredTokens(Instant.now());
    }
}
