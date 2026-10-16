package vn.edu.uit.loyalty.web.rest;

import static vn.edu.uit.loyalty.security.SecurityUtils.JWT_ALGORITHM;
import static vn.edu.uit.loyalty.security.SecurityUtils.MEMBER_ID_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.ROLE_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.STORE_ID_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.USER_ID_CLAIM;

import jakarta.validation.Valid;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.UserAccountDetailsService.UserAccountDetails;
import vn.edu.uit.loyalty.service.OtpVerificationService;
import vn.edu.uit.loyalty.service.RefreshTokenService;
import vn.edu.uit.loyalty.service.dto.request.LoginRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.RegisterRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.VerifyOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RegisterResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VerifyOtpResponseDTO;

/**
 * Controller to authenticate users and manage accounts.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private AuthenticationManagerBuilder authenticationManagerBuilder;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private OtpVerificationService otpVerificationService;

    @Value("${jhipster.security.authentication.jwt.token-validity-in-seconds:0}")
    private long tokenValidityInSeconds;

    /**
     * Authenticate user and return LoginResponseDTO
     */
    @PostMapping({ "/login" })
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequestDTO) {
        var authenticationToken = new UsernamePasswordAuthenticationToken(loginRequestDTO.getEmail(), loginRequestDTO.getPassword());
        var authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        LoginResponseDTO loginResponseDTO = this.createLoginResponse(authentication);

        return ResponseEntity.ok(loginResponseDTO);
    }

    /**
     * Register a new user account.
     */
    @PostMapping({ "/register" })
    public ResponseEntity<RegisterResponseDTO> registerAccount(@Valid @RequestBody RegisterRequestDTO registrationDTO) {
        LOG.debug("REST request to register account : {}", registrationDTO.getEmail());

        if (userAccountRepository.findOneByEmailIgnoreCase(registrationDTO.getEmail()).isPresent()) {
            throw new vn.edu.uit.loyalty.service.EmailAlreadyUsedException();
        }

        this.otpVerificationService.createOtpVerification(registrationDTO);

        RegisterResponseDTO registerResponseDTO = RegisterResponseDTO.builder()
            .message("OTP sent successfully. Please check your email")
            .expiresInSeconds(300)
            .build();

        return ResponseEntity.ok(registerResponseDTO);
    }

    /**
     * Verify OTP and create account
     */
    @PostMapping({ "/verify-otp" })
    public ResponseEntity<VerifyOtpResponseDTO> verifyOtp(@Valid @RequestBody VerifyOtpRequestDTO verifyOtpRequestDTO) {
        OtpVerificationService.RegistationResult result = this.otpVerificationService.verifyOtp(verifyOtpRequestDTO);
        UserAccount user = result.userAccount();
        Member member = result.member();
        String accessToken = this.createAccessToken(user.getId(), user.getEmail(), user.getRole(), member.getId(), null);
        String refreshToken = this.refreshTokenService.createRefreshToken(user);

        VerifyOtpResponseDTO response = VerifyOtpResponseDTO.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .expiresIn(this.tokenValidityInSeconds)
            .user(
                VerifyOtpResponseDTO.UserResponse.builder()
                    .id(user.getId())
                    .memberId(member.getId())
                    .email(user.getEmail())
                    .name(user.getName())
                    .role(user.getRole())
                    .qrCode(member.getQrCode())
                    .build()
            )
            .build();

        return ResponseEntity.ok(response);
    }

    public String createAccessToken(Long userId, String email, Role role, Long memberId, Long storeId) {
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plus(this.tokenValidityInSeconds, ChronoUnit.SECONDS))
            .subject(email);

        if (userId != null) builder.claim(USER_ID_CLAIM, userId);
        if (memberId != null) builder.claim(MEMBER_ID_CLAIM, memberId);
        if (storeId != null) builder.claim(STORE_ID_CLAIM, storeId);
        if (role != null) builder.claim(ROLE_CLAIM, role.name());

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();

        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, builder.build())).getTokenValue();
    }

    public LoginResponseDTO createLoginResponse(Authentication authentication) {
        UserAccountDetails user = (UserAccountDetails) authentication.getPrincipal();

        Long userId = user.getId();
        String email = user.getUsername();
        Role role = user.getRole();
        Long memberId = user.getMemberId();
        Long storeId = user.getStoreId();

        String accessToken = this.createAccessToken(userId, email, role, memberId, storeId);

        UserAccount userAccount = this.userAccountRepository
            .findOneByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found"));

        LoginResponseDTO response = new LoginResponseDTO();
        response.setAccessToken(accessToken);
        response.setExpiresIn((int) this.tokenValidityInSeconds);
        response.setRole(role);
        response.setRefreshToken(this.refreshTokenService.createRefreshToken(userAccount));
        return response;
    }
}
