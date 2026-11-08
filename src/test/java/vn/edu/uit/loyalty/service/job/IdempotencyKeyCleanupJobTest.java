package vn.edu.uit.loyalty.service.job;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;

@ExtendWith(MockitoExtension.class)
class IdempotencyKeyCleanupJobTest {

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @InjectMocks
    private IdempotencyKeyCleanupJob idempotencyKeyCleanupJob;

    @Test
    void cleanupExpiredIdempotencyKeys_success() {
        when(idempotencyKeyRepository.deleteExpiredKeys(any(Instant.class))).thenReturn(5);

        idempotencyKeyCleanupJob.cleanupExpiredIdempotencyKeys();

        verify(idempotencyKeyRepository).deleteExpiredKeys(any(Instant.class));
    }

    @Test
    void cleanupExpiredIdempotencyKeys_noExpiredKeys() {
        when(idempotencyKeyRepository.deleteExpiredKeys(any(Instant.class))).thenReturn(0);

        idempotencyKeyCleanupJob.cleanupExpiredIdempotencyKeys();

        verify(idempotencyKeyRepository).deleteExpiredKeys(any(Instant.class));
    }
}
