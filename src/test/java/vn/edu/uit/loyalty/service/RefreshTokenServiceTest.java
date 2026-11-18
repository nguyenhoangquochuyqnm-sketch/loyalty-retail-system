package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.JwtUtil;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private TokenDenyListService tokenDenylistService;

    @Mock
    private SecretKey jwtSecretKey;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @Test
    void createRefreshToken_ExistingUser_SavesHashedTokenAndReturnsRaw() {
        UserAccount user = UserAccount.builder()
            .id(10L)
            .email("customer@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .build();
        when(userAccountRepository.findOneByEmailIgnoreCase("customer@loyalty.local")).thenReturn(Optional.of(user));

        String rawToken = refreshTokenService.createRefreshToken("customer@loyalty.local");

        assertThat(rawToken).isNotBlank();
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getTokenHash()).hasSize(64).isNotEqualTo(rawToken);
        assertThat(saved.getRevokedAt()).isNull();
        assertThat(saved.getExpiresAt()).isAfter(Instant.now().plus(6, ChronoUnit.DAYS));
    }

    @Test
    void verifyRefreshToken_ValidActiveToken_RotatesAndReturnsLoginResponse() {
        UserAccount user = UserAccount.builder()
            .id(10L)
            .email("customer@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .build();
        RefreshToken existing = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(existing));
        when(refreshTokenRepository.revokeIfActive(eq(1L), any(Instant.class))).thenReturn(1);
        when(jwtUtil.createAccessToken(user)).thenReturn("new-access-jwt");
        when(jwtUtil.getTokenValidityInSeconds()).thenReturn(1800L);

        LoginResponseDTO response = refreshTokenService.verifyRefreshToken("raw-token");

        assertThat(response.getAccessToken()).isEqualTo("new-access-jwt");
        assertThat(response.getRefreshToken()).isNotBlank().isNotEqualTo("raw-token");
        assertThat(response.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(response.getExpiresIn()).isEqualTo(1800);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void verifyRefreshToken_UnknownToken_ThrowsInvalidTokenException() {
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refreshTokenService.verifyRefreshToken("unknown")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void verifyRefreshToken_ExpiredToken_ThrowsInvalidTokenException() {
        UserAccount user = UserAccount.builder().id(10L).role(Role.CUSTOMER).status(AccountStatus.ACTIVE).build();
        RefreshToken expired = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().minus(1, ChronoUnit.MINUTES))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> refreshTokenService.verifyRefreshToken("expired")).isInstanceOf(InvalidTokenException.class);
        verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
    }

    @Test
    void verifyRefreshToken_AlreadyRevoked_ThrowsInvalidTokenException() {
        UserAccount user = UserAccount.builder().id(10L).role(Role.CUSTOMER).status(AccountStatus.ACTIVE).build();
        RefreshToken revoked = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(revoked));
        when(refreshTokenRepository.revokeIfActive(eq(1L), any(Instant.class))).thenReturn(0);

        assertThatThrownBy(() -> refreshTokenService.verifyRefreshToken("revoked")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void verifyRefreshToken_LockedAccount_Throws403AccountLocked() {
        UserAccount locked = UserAccount.builder()
            .id(10L)
            .email("locked@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.LOCKED)
            .build();
        RefreshToken token = RefreshToken.builder()
            .id(1L)
            .user(locked)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(token));
        when(refreshTokenRepository.revokeIfActive(eq(1L), any(Instant.class))).thenReturn(1);

        assertThatThrownBy(() -> refreshTokenService.verifyRefreshToken("raw"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.ACCOUNT_LOCKED);
            });
    }

    @Test
    void verifyRefreshToken_InactiveStoreStaff_Throws403StoreInactive() {
        Store inactiveStore = new Store();
        inactiveStore.setId(5L);
        inactiveStore.setStatus(StoreStatus.INACTIVE);
        UserAccount cashier = UserAccount.builder()
            .id(11L)
            .email("cashier@loyalty.local")
            .role(Role.CASHIER)
            .status(AccountStatus.ACTIVE)
            .store(inactiveStore)
            .build();
        RefreshToken token = RefreshToken.builder()
            .id(2L)
            .user(cashier)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(token));
        when(refreshTokenRepository.revokeIfActive(eq(2L), any(Instant.class))).thenReturn(1);

        assertThatThrownBy(() -> refreshTokenService.verifyRefreshToken("raw"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
            });
    }

    @Test
    void logout_SingleDeviceWithMatchingAccessToken_DenylistsAndRevokesAndLogsAudit() {
        UserAccount user = UserAccount.builder()
            .id(10L)
            .email("customer@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .build();
        RefreshToken token = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        Instant accessExp = Instant.now().plus(15, ChronoUnit.MINUTES);
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(token));
        when(jwtUtil.parseAccessTokenLeniently("Bearer access-jwt", jwtSecretKey)).thenReturn(
            Optional.of(new JwtUtil.AccessTokenClaims(10L, "jti-123", accessExp))
        );

        refreshTokenService.logout("raw-token", false, "Bearer access-jwt");

        verify(tokenDenylistService).denylistToken("jti-123", accessExp);
        verify(refreshTokenRepository).revokeIfActive(eq(1L), any(Instant.class));
        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("LOGOUT");
        assertThat(logCaptor.getValue().getReason()).isEqualTo("SINGLE_DEVICE");
    }

    @Test
    void logout_AllDevices_RevokesAllTokens() {
        UserAccount user = UserAccount.builder()
            .id(10L)
            .email("customer@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .build();
        RefreshToken token = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(token));
        when(jwtUtil.parseAccessTokenLeniently(null, jwtSecretKey)).thenReturn(Optional.empty());

        refreshTokenService.logout("raw-token", true, null);

        verify(refreshTokenRepository).revokeAllByUserId(eq(10L), any(Instant.class));
        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getReason()).isEqualTo("ALL_DEVICES");
    }

    @Test
    void logout_UnknownRefreshToken_ReturnsIdempotently() {
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.empty());

        refreshTokenService.logout("unknown", false, null);

        verifyNoInteractions(tokenDenylistService, auditLogRepository);
    }

    @Test
    void logout_OwnerMismatch_WritesAuditLogAndThrows403TokenOwnerMismatch() {
        UserAccount user = UserAccount.builder()
            .id(10L)
            .email("customer@loyalty.local")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .build();
        RefreshToken token = RefreshToken.builder()
            .id(1L)
            .user(user)
            .tokenHash("hash")
            .expiresAt(Instant.now().plus(1, ChronoUnit.DAYS))
            .build();
        when(refreshTokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.of(token));
        when(jwtUtil.parseAccessTokenLeniently("Bearer other-jwt", jwtSecretKey)).thenReturn(
            Optional.of(new JwtUtil.AccessTokenClaims(99L, "jti-other", Instant.now().plus(10, ChronoUnit.MINUTES)))
        );

        assertThatThrownBy(() -> refreshTokenService.logout("raw-token", false, "Bearer other-jwt"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.TOKEN_OWNER_MISMATCH);
            });

        verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
        verify(refreshTokenRepository, never()).revokeAllByUserId(any(), any());
        verifyNoInteractions(tokenDenylistService);
        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getReason()).isEqualTo(ErrorConstants.TOKEN_OWNER_MISMATCH);
    }
}
