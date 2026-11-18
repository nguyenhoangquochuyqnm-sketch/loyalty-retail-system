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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.OtpVerification;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.OtpVerificationRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.service.dto.request.VerifyOtpRequestDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class OtpVerificationServiceTest {

    @Mock
    private OtpVerificationRepository otpVerificationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MailService mailService;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private MembershipTierRepository membershipTierRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private WalletRepository walletRepository;

    @InjectMocks
    private OtpVerificationService otpVerificationService;

    @Test
    void createOtpVerification_NewEmail_SavesNormalizedRecordAndSendsMail() {
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> {
            String raw = inv.getArgument(0);
            return "password123".equals(raw) ? "pw-hash" : "otp-hash";
        });
        when(otpVerificationRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.empty());

        otpVerificationService.createOtpVerification("  USER@Example.com ", "Nguyen Van A", "password123");

        ArgumentCaptor<OtpVerification> captor = ArgumentCaptor.forClass(OtpVerification.class);
        verify(otpVerificationRepository).save(captor.capture());
        OtpVerification saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("user@example.com");
        assertThat(saved.getName()).isEqualTo("Nguyen Van A");
        assertThat(saved.getPasswordHash()).isEqualTo("pw-hash");
        assertThat(saved.getOtpHash()).isEqualTo("otp-hash");
        assertThat(saved.getAttempts()).isZero();
        assertThat(saved.getConsumedAt()).isNull();
        assertThat(saved.getExpiresAt()).isAfter(Instant.now().plus(4, ChronoUnit.MINUTES));

        verify(mailService).sendOtpEmail(eq("user@example.com"), eq("Nguyen Van A"), anyString());
    }

    @Test
    void createOtpVerification_ExistingConsumedRecord_ResetsConsumedAtAndAttempts() {
        OtpVerification existing = OtpVerification.builder()
            .id(10L)
            .email("user@example.com")
            .name("Old Name")
            .passwordHash("old-pw")
            .otpHash("old-otp")
            .attempts(4)
            .expiresAt(Instant.now().minus(1, ChronoUnit.MINUTES))
            .consumedAt(Instant.now().minus(2, ChronoUnit.MINUTES))
            .build();
        when(passwordEncoder.encode(anyString())).thenReturn("new-hash");
        when(otpVerificationRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(existing));

        otpVerificationService.createOtpVerification("user@example.com", "New Name", "newpassword123");

        verify(otpVerificationRepository).save(existing);
        assertThat(existing.getName()).isEqualTo("New Name");
        assertThat(existing.getAttempts()).isZero();
        assertThat(existing.getConsumedAt()).isNull();
        assertThat(existing.getExpiresAt()).isAfter(Instant.now().plus(4, ChronoUnit.MINUTES));
    }

    @Test
    void resendOtp_PendingPastCooldown_UpdatesOtpAndSendsMail() {
        OtpVerification existing = OtpVerification.builder()
            .id(1L)
            .email("user@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw-hash")
            .otpHash("old-otp-hash")
            .attempts(2)
            .expiresAt(Instant.now().plus(3, ChronoUnit.MINUTES))
            .consumedAt(null)
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode(anyString())).thenReturn("new-otp-hash");

        otpVerificationService.resendOtp(" USER@Example.com ");

        verify(otpVerificationRepository).save(existing);
        assertThat(existing.getOtpHash()).isEqualTo("new-otp-hash");
        assertThat(existing.getAttempts()).isZero();
        assertThat(existing.getExpiresAt()).isAfter(Instant.now().plus(4, ChronoUnit.MINUTES));
        verify(mailService).sendOtpEmail(eq("user@example.com"), eq("Nguyen Van A"), anyString());
    }

    @Test
    void resendOtp_MissingRegistration_Throws404NoPendingRegistration() {
        when(otpVerificationRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> otpVerificationService.resendOtp("missing@example.com"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NO_PENDING_REGISTRATION);
            });

        verifyNoInteractions(mailService);
    }

    @Test
    void resendOtp_AlreadyConsumed_Throws404NoPendingRegistration() {
        OtpVerification consumed = OtpVerification.builder()
            .email("user@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw")
            .otpHash("otp")
            .attempts(0)
            .expiresAt(Instant.now().plus(2, ChronoUnit.MINUTES))
            .consumedAt(Instant.now().minus(1, ChronoUnit.MINUTES))
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(consumed));

        assertThatThrownBy(() -> otpVerificationService.resendOtp("user@example.com"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NO_PENDING_REGISTRATION);
            });
    }

    @Test
    void resendOtp_WithinCooldown_Throws429TooManyRequests() {
        OtpVerification recent = OtpVerification.builder()
            .email("user@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw")
            .otpHash("otp")
            .attempts(0)
            .expiresAt(Instant.now().plus(4, ChronoUnit.MINUTES).plusSeconds(45))
            .consumedAt(null)
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(recent));

        assertThatThrownBy(() -> otpVerificationService.resendOtp("user@example.com"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.TOO_MANY_REQUESTS);
            });

        verify(otpVerificationRepository, never()).save(any());
        verifyNoInteractions(mailService);
    }

    @Test
    void verifyOtp_ValidOtp_CreatesUserMemberAndWallet() {
        OtpVerification pending = OtpVerification.builder()
            .id(1L)
            .email("a@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw-hash")
            .otpHash("otp-hash")
            .attempts(0)
            .expiresAt(Instant.now().plus(3, ChronoUnit.MINUTES))
            .consumedAt(null)
            .build();
        MembershipTier silverTier = new MembershipTier();
        silverTier.setId(1L);
        silverTier.setName("Silver");

        when(otpVerificationRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(pending));
        when(passwordEncoder.matches("123456", "otp-hash")).thenReturn(true);
        when(membershipTierRepository.findByNameIgnoreCase("Silver")).thenReturn(Optional.of(silverTier));

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail(" A@Example.com ");
        request.setOtp("123456");

        OtpVerificationService.RegistationResult result = otpVerificationService.verifyOtp(request);

        assertThat(pending.getConsumedAt()).isNotNull();
        verify(otpVerificationRepository).save(pending);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).save(userCaptor.capture());
        UserAccount savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("a@example.com");
        assertThat(savedUser.getName()).isEqualTo("Nguyen Van A");
        assertThat(savedUser.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(savedUser.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(savedUser.isEmailVerified()).isTrue();

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).save(memberCaptor.capture());
        Member savedMember = memberCaptor.getValue();
        assertThat(savedMember.getTier()).isSameAs(silverTier);
        assertThat(savedMember.getQrCode()).isNotBlank();

        ArgumentCaptor<Wallet> walletCaptor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(walletCaptor.capture());
        Wallet savedWallet = walletCaptor.getValue();
        assertThat(savedWallet.getBalanceCache()).isZero();
        assertThat(savedWallet.getMember()).isSameAs(savedMember);

        assertThat(result.userAccount()).isSameAs(savedUser);
        assertThat(result.member()).isSameAs(savedMember);
    }

    @Test
    void verifyOtp_WrongOtpUnderLimit_IncrementsAttemptsAndThrows400InvalidOtp() {
        OtpVerification pending = OtpVerification.builder()
            .id(1L)
            .email("a@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw-hash")
            .otpHash("otp-hash")
            .attempts(1)
            .expiresAt(Instant.now().plus(3, ChronoUnit.MINUTES))
            .consumedAt(null)
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(pending));
        when(passwordEncoder.matches("000000", "otp-hash")).thenReturn(false);

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("000000");

        assertThatThrownBy(() -> otpVerificationService.verifyOtp(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_OTP);
            });

        assertThat(pending.getAttempts()).isEqualTo(2);
        verify(otpVerificationRepository).save(pending);
        verify(otpVerificationRepository, never()).delete(any(OtpVerification.class));
        verifyNoInteractions(userAccountRepository, memberRepository, walletRepository);
    }

    @Test
    void verifyOtp_FifthWrongAttempt_DeletesPendingRecordAndThrows429OtpAttemptsExceeded() {
        OtpVerification pending = OtpVerification.builder()
            .id(1L)
            .email("a@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw-hash")
            .otpHash("otp-hash")
            .attempts(4)
            .expiresAt(Instant.now().plus(3, ChronoUnit.MINUTES))
            .consumedAt(null)
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(pending));
        when(passwordEncoder.matches("000000", "otp-hash")).thenReturn(false);

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("000000");

        assertThatThrownBy(() -> otpVerificationService.verifyOtp(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OTP_ATTEMPTS_EXCEEDED);
            });

        verify(otpVerificationRepository).delete(pending);
        verify(otpVerificationRepository, never()).save(any());
        verifyNoInteractions(userAccountRepository, memberRepository, walletRepository);
    }

    @Test
    void verifyOtp_ExpiredOtp_Throws400InvalidOtp() {
        OtpVerification expired = OtpVerification.builder()
            .id(1L)
            .email("a@example.com")
            .name("Nguyen Van A")
            .passwordHash("pw-hash")
            .otpHash("otp-hash")
            .attempts(0)
            .expiresAt(Instant.now().minus(1, ChronoUnit.MINUTES))
            .consumedAt(null)
            .build();
        when(otpVerificationRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(expired));

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("123456");

        assertThatThrownBy(() -> otpVerificationService.verifyOtp(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_OTP);
            });
    }
}
