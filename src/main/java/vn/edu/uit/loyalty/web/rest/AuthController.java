package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.JwtUtil;
import vn.edu.uit.loyalty.security.UserAccountDetailsService.UserAccountDetails;
import vn.edu.uit.loyalty.service.OtpVerificationService;
import vn.edu.uit.loyalty.service.RefreshTokenService;
import vn.edu.uit.loyalty.service.dto.request.ExchangeTokenRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.LoginRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.LogoutRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.RegisterRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.ResendOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.VerifyOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RegisterResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VerifyOtpResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@RestController
@RequestMapping({ "/api/v1/auth", "/api/auth" })
public class AuthController {

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuthenticationManagerBuilder authenticationManagerBuilder;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private OtpVerificationService otpVerificationService;

    // ──────────────────────────────────────────────────────────────
    // LOGIN
    // ──────────────────────────────────────────────────────────────
    @PostMapping({ "/login" })
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequestDTO) {
        var authenticationToken = new UsernamePasswordAuthenticationToken(loginRequestDTO.getEmail(), loginRequestDTO.getPassword());
        Authentication authentication;
        try {
            authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);
        } catch (InternalAuthenticationServiceException ex) {
            if (ex.getCause() instanceof ResponseStatusException rse) {
                throw rse;
            }
            throw ex;
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);

        LoginResponseDTO loginResponseDTO = this.createLoginResponse(authentication);

        return ResponseEntity.ok(loginResponseDTO);
    }

    // ──────────────────────────────────────────────────────────────
    // REGISTER
    // ──────────────────────────────────────────────────────────────
    @PostMapping({ "/register" })
    public ResponseEntity<RegisterResponseDTO> registerAccount(@Valid @RequestBody RegisterRequestDTO registrationDTO) {
        LOG.debug("REST request to register account : {}", registrationDTO.getEmail());

        if (userAccountRepository.findOneByEmailIgnoreCase(registrationDTO.getEmail().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS);
        }

        this.otpVerificationService.createOtpVerification(
            registrationDTO.getEmail(),
            registrationDTO.getName(),
            registrationDTO.getPassword()
        );

        RegisterResponseDTO registerResponseDTO = RegisterResponseDTO.builder()
            .message("OTP sent successfully. Please check your email.")
            .expiresInSeconds(300)
            .build();

        return ResponseEntity.ok(registerResponseDTO);
    }

    // ──────────────────────────────────────────────────────────────
    // VERIFY OTP
    // ──────────────────────────────────────────────────────────────
    @PostMapping({ "/verify-otp" })
    public ResponseEntity<VerifyOtpResponseDTO> verifyOtp(@Valid @RequestBody VerifyOtpRequestDTO verifyOtpRequestDTO) {
        OtpVerificationService.RegistationResult result = this.otpVerificationService.verifyOtp(verifyOtpRequestDTO);
        UserAccount user = result.userAccount();
        Member member = result.member();
        String accessToken = this.jwtUtil.createAccessToken(user.getId(), user.getEmail(), user.getRole(), member.getId(), null);
        String refreshToken = this.refreshTokenService.createRefreshToken(user.getEmail());

        VerifyOtpResponseDTO response = VerifyOtpResponseDTO.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .expiresIn(this.jwtUtil.getTokenValidityInSeconds())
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

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ──────────────────────────────────────────────────────────────
    // RESEND OTP
    // ──────────────────────────────────────────────────────────────
    @PostMapping({ "/resend-otp" })
    public ResponseEntity<RegisterResponseDTO> resendOtp(@Valid @RequestBody ResendOtpRequestDTO resendOtpRequestDTO) {
        if (userAccountRepository.findOneByEmailIgnoreCase(resendOtpRequestDTO.email().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS);
        }

        this.otpVerificationService.resendOtp(resendOtpRequestDTO.email());

        RegisterResponseDTO registerResponseDTO = RegisterResponseDTO.builder()
            .message("OTP sent successfully. Please check your email.")
            .expiresInSeconds(300)
            .build();

        return ResponseEntity.ok(registerResponseDTO);
    }

    // ──────────────────────────────────────────────────────────────
    // VERIFY AND ISSUE NEW REFRESH TOKEN
    // ──────────────────────────────────────────────────────────────
    @PostMapping({ "/refresh" })
    public ResponseEntity<LoginResponseDTO> exchangeToken(@Valid @RequestBody ExchangeTokenRequestDTO exchangeTokenRequestDTO) {
        LoginResponseDTO loginResponseDTO = this.refreshTokenService.verifyRefreshToken(exchangeTokenRequestDTO.refreshToken());

        return ResponseEntity.ok(loginResponseDTO);
    }

    // ──────────────────────────────────────────────────────────────
    // LOGOUT
    // ──────────────────────────────────────────────────────────────
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        @Valid @RequestBody LogoutRequestDTO logoutRequestDTO,
        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader
    ) {
        this.refreshTokenService.logout(logoutRequestDTO.refreshToken(), logoutRequestDTO.allDevices(), authHeader);
        return ResponseEntity.noContent().build();
    }

    // ──────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────

    private LoginResponseDTO createLoginResponse(Authentication authentication) {
        UserAccountDetails user = (UserAccountDetails) authentication.getPrincipal();

        String accessToken = this.jwtUtil.createAccessToken(user);

        LoginResponseDTO response = new LoginResponseDTO();
        response.setAccessToken(accessToken);
        response.setExpiresIn((int) this.jwtUtil.getTokenValidityInSeconds());
        response.setRole(user.getRole());
        response.setRefreshToken(this.refreshTokenService.createRefreshToken(user.getUsername()));
        return response;
    }
}
