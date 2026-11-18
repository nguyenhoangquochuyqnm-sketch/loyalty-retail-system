package vn.edu.uit.loyalty.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
@Transactional
public class OtpVerificationService {

    private static final Logger LOG = LoggerFactory.getLogger(OtpVerificationService.class);
    private static final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    private OtpVerificationRepository otpVerificationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MailService mailService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private MembershipTierRepository membershipTierRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private WalletRepository walletRepository;

    public record RegistationResult(UserAccount userAccount, Member member) {}

    public String generateOtp() {
        int otp = secureRandom.nextInt(1_000_000);
        return "%06d".formatted(otp);
    }

    public void createOtpVerification(String email, String name, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        String otpCode = generateOtp();
        LOG.info("=== [DEV] OTP Code for {}: {} ===", normalizedEmail, otpCode);
        String otpHash = passwordEncoder.encode(otpCode);
        String passwordHash = passwordEncoder.encode(password);
        Instant expiresAt = Instant.now().plus(5, ChronoUnit.MINUTES);

        OtpVerification otpVerification = this.otpVerificationRepository
            .findByEmailIgnoreCase(normalizedEmail)
            .orElseGet(OtpVerification::new);
        otpVerification.setEmail(normalizedEmail);
        otpVerification.setName(name);
        otpVerification.setPasswordHash(passwordHash);
        otpVerification.setOtpHash(otpHash);
        otpVerification.setAttempts(0);
        otpVerification.setExpiresAt(expiresAt);
        otpVerification.setConsumedAt(null);
        this.otpVerificationRepository.save(otpVerification);

        LOG.info("Saved OTP verification for email: {}", normalizedEmail);
        mailService.sendOtpEmail(normalizedEmail, name, otpCode);
    }

    public void resendOtp(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        OtpVerification otpVerification = this.otpVerificationRepository
            .findByEmailIgnoreCase(normalizedEmail)
            .filter(o -> o.getConsumedAt() == null)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.NO_PENDING_REGISTRATION));

        Instant now = Instant.now();
        if (otpVerification.getExpiresAt().isAfter(now.plus(4, ChronoUnit.MINUTES))) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorConstants.TOO_MANY_REQUESTS);
        }

        String otpCode = generateOtp();
        LOG.info("=== [DEV] Resend OTP Code for {}: {} ===", normalizedEmail, otpCode);
        otpVerification.setOtpHash(passwordEncoder.encode(otpCode));
        otpVerification.setAttempts(0);
        otpVerification.setExpiresAt(now.plus(5, ChronoUnit.MINUTES));
        this.otpVerificationRepository.save(otpVerification);

        mailService.sendOtpEmail(otpVerification.getEmail(), otpVerification.getName(), otpCode);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RegistationResult verifyOtp(VerifyOtpRequestDTO verifyOtpRequestDTO) {
        String email = verifyOtpRequestDTO.getEmail().trim().toLowerCase();

        OtpVerification otpVerification = this.otpVerificationRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_OTP));

        if (otpVerification.getConsumedAt() != null || otpVerification.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_OTP);
        }

        if (otpVerification.getAttempts() >= 5) {
            this.otpVerificationRepository.delete(otpVerification);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorConstants.OTP_ATTEMPTS_EXCEEDED);
        }

        if (!passwordEncoder.matches(verifyOtpRequestDTO.getOtp(), otpVerification.getOtpHash())) {
            int attempts = otpVerification.getAttempts() + 1;
            if (attempts >= 5) {
                this.otpVerificationRepository.delete(otpVerification);
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorConstants.OTP_ATTEMPTS_EXCEEDED);
            }
            otpVerification.setAttempts(attempts);
            this.otpVerificationRepository.save(otpVerification);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_OTP);
        }

        otpVerification.setConsumedAt(Instant.now());
        this.otpVerificationRepository.save(otpVerification);

        // create user account and save in DB
        UserAccount userAccount = new UserAccount();
        userAccount.setEmail(email);
        userAccount.setName(otpVerification.getName());
        userAccount.setPasswordHash(otpVerification.getPasswordHash());
        userAccount.setRole(Role.CUSTOMER);
        userAccount.setStatus(AccountStatus.ACTIVE);
        userAccount.setEmailVerified(true);
        userAccount.setCreatedAt(Instant.now());
        this.userAccountRepository.save(userAccount);

        // create member with uique QR code for userAccount with assigned default
        // membership tier
        MembershipTier tier = this.membershipTierRepository
            .findByNameIgnoreCase("Silver")
            .or(() -> this.membershipTierRepository.findFirstByOrderByRankOrderAsc())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "NO_MEMBERSHIP"));
        Member member = new Member();
        member.setUser(userAccount);
        member.setTier(tier);
        member.setQrCode(UUID.randomUUID().toString());
        member.setCreatedAt(Instant.now());
        member.setTierChangedAt(Instant.now());
        this.memberRepository.save(member);

        // create wallet and assign it to member with balance = 0
        Wallet wallet = new Wallet();
        wallet.setMember(member);
        wallet.setBalanceCache(0);
        wallet.setVersion(0L);
        wallet.setUpdatedAt(Instant.now());
        this.walletRepository.save(wallet);

        return new RegistationResult(userAccount, member);
    }
}
