package vn.edu.uit.loyalty.service;

import jakarta.validation.Valid;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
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
import vn.edu.uit.loyalty.service.dto.request.RegisterRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.ResendOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.VerifyOtpRequestDTO;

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
        return String.format("%06d", otp);
    }

    public void createOtpVerification(String email, String name, String password) {
        String otpCode = generateOtp();
        LOG.info("=== [DEV] OTP Code for {}: {} ===", email, otpCode);
        String otpHash = passwordEncoder.encode(otpCode);

        Optional<OtpVerification> otpVerificationOptional = this.otpVerificationRepository.findByEmailIgnoreCase(email);

        if (otpVerificationOptional.isPresent()) {
            OtpVerification otpVerification = otpVerificationOptional.get();
            if (name != null) {
                otpVerification.setName(name);
            }
            if (password != null) {
                otpVerification.setPasswordHash(passwordEncoder.encode(password));
            }
            otpVerification.setOtpHash(otpHash);
            otpVerification.setAttempts(0);
            otpVerification.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            this.otpVerificationRepository.save(otpVerification);

            LOG.info("Updated OTP verification for email: {}", email);
        } else {
            OtpVerification otpVerification = OtpVerification.builder()
                .email(email)
                .name(name)
                .passwordHash(passwordEncoder.encode(password))
                .otpHash(otpHash)
                .attempts(0)
                .expiresAt(Instant.now().plus(5, ChronoUnit.MINUTES))
                .build();
            this.otpVerificationRepository.save(otpVerification);

            LOG.info("Created OTP verification for email: {}", email);
        }

        mailService.sendOtpEmail(email, name, otpCode);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RegistationResult verifyOtp(VerifyOtpRequestDTO verifyOtpRequestDTO) {
        String email = verifyOtpRequestDTO.getEmail().trim().toLowerCase();

        OtpVerification otpVerification = this.otpVerificationRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_OTP"));

        if (otpVerification.getConsumedAt() != null || otpVerification.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_OTP");
        }

        if (otpVerification.getAttempts() >= 5) {
            this.otpVerificationRepository.delete(otpVerification);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS");
        }

        if (!passwordEncoder.matches(verifyOtpRequestDTO.getOtp(), otpVerification.getOtpHash())) {
            otpVerification.setAttempts(otpVerification.getAttempts() + 1);
            this.otpVerificationRepository.save(otpVerification);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_OTP");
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

    public void resendOtpVerification(ResendOtpRequestDTO resendOtpRequestDTO) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'resendOtpVerification'");
    }
}
