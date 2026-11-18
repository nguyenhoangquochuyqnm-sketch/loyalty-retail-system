package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.JwtUtil;
import vn.edu.uit.loyalty.security.UserAccountDetailsService.UserAccountDetails;
import vn.edu.uit.loyalty.service.InvalidTokenException;
import vn.edu.uit.loyalty.service.OtpVerificationService;
import vn.edu.uit.loyalty.service.RefreshTokenService;
import vn.edu.uit.loyalty.service.dto.request.ExchangeTokenRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.LoginRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.LogoutRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.RegisterRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.ResendOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.VerifyOtpRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.LoginResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthenticationManagerBuilder authenticationManagerBuilder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private OtpVerificationService otpVerificationService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void login_ValidCredentialsOnV1Endpoint_Returns200WithTokens() throws Exception {
        UserAccountDetails details = new UserAccountDetails(
            "customer@loyalty.local",
            "hashed",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            4L,
            Role.CUSTOMER,
            null,
            1L
        );
        Authentication auth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        when(authenticationManagerBuilder.getObject()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtUtil.createAccessToken(details)).thenReturn("access-jwt");
        when(jwtUtil.getTokenValidityInSeconds()).thenReturn(1800L);
        when(refreshTokenService.createRefreshToken("customer@loyalty.local")).thenReturn("refresh-raw");

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("customer@loyalty.local");
        request.setPassword("password123");

        mockMvc
            .perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").value("access-jwt"))
            .andExpect(jsonPath("$.refreshToken").value("refresh-raw"))
            .andExpect(jsonPath("$.expiresIn").value(1800))
            .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void login_ValidCredentialsOnAliasEndpoint_Returns200() throws Exception {
        UserAccountDetails details = new UserAccountDetails(
            "cashier@loyalty.local",
            "hashed",
            List.of(new SimpleGrantedAuthority("ROLE_CASHIER")),
            3L,
            Role.CASHIER,
            1L,
            null
        );
        Authentication auth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        when(authenticationManagerBuilder.getObject()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtUtil.createAccessToken(details)).thenReturn("access-jwt");
        when(jwtUtil.getTokenValidityInSeconds()).thenReturn(1800L);
        when(refreshTokenService.createRefreshToken("cashier@loyalty.local")).thenReturn("refresh-raw");

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("cashier@loyalty.local");
        request.setPassword("password123");

        mockMvc
            .perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("CASHIER"));
    }

    @Test
    void login_BadCredentials_Returns401InvalidCredentials() throws Exception {
        when(authenticationManagerBuilder.getObject()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("customer@loyalty.local");
        request.setPassword("wrongpass");

        mockMvc
            .perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_CREDENTIALS));
    }

    @Test
    void login_LockedAccountWrappedInInternalAuthException_Returns403AccountLocked() throws Exception {
        when(authenticationManagerBuilder.getObject()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any())).thenThrow(
            new InternalAuthenticationServiceException(
                "Locked",
                new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.ACCOUNT_LOCKED)
            )
        );

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("locked@loyalty.local");
        request.setPassword("password123");

        mockMvc
            .perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.ACCOUNT_LOCKED));
    }

    @Test
    void login_InactiveStoreWrappedInInternalAuthException_Returns403StoreInactive() throws Exception {
        when(authenticationManagerBuilder.getObject()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any())).thenThrow(
            new InternalAuthenticationServiceException(
                "Store inactive",
                new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE)
            )
        );

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("cashier@loyalty.local");
        request.setPassword("password123");

        mockMvc
            .perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_INACTIVE));
    }

    @Test
    void login_InvalidRequest_Returns400ValidationError() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("");
        request.setPassword("12");

        mockMvc
            .perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(authenticationManagerBuilder);
    }

    @Test
    void register_ValidRequest_Returns200() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("new@example.com")).thenReturn(Optional.empty());
        doNothing().when(otpVerificationService).createOtpVerification("new@example.com", "Nguyen Van A", "password123");

        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setEmail("new@example.com");
        request.setName("Nguyen Van A");
        request.setPassword("password123");

        mockMvc
            .perform(
                post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("OTP sent successfully. Please check your email."))
            .andExpect(jsonPath("$.expiresInSeconds").value(300));

        verify(otpVerificationService).createOtpVerification("new@example.com", "Nguyen Van A", "password123");
    }

    @Test
    void register_ExistingEmail_Returns409EmailExists() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("existing@example.com")).thenReturn(Optional.of(new UserAccount()));

        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setEmail("existing@example.com");
        request.setName("Nguyen Van A");
        request.setPassword("password123");

        mockMvc
            .perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.EMAIL_EXISTS));

        verifyNoInteractions(otpVerificationService);
    }

    @Test
    void register_InvalidRequest_Returns400ValidationError() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setEmail("bad-email");
        request.setName("A");
        request.setPassword("short");

        mockMvc
            .perform(
                post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(otpVerificationService);
    }

    @Test
    void verifyOtp_ValidOtp_Returns201CreatedWithUserAndTokens() throws Exception {
        UserAccount user = UserAccount.builder().id(42L).email("a@example.com").name("Nguyen Van A").role(Role.CUSTOMER).build();
        Member member = new Member();
        member.setId(1234L);
        member.setQrCode("opaque-token-xyz");
        when(otpVerificationService.verifyOtp(any(VerifyOtpRequestDTO.class))).thenReturn(
            new OtpVerificationService.RegistationResult(user, member)
        );
        when(jwtUtil.createAccessToken(42L, "a@example.com", Role.CUSTOMER, 1234L, null)).thenReturn("access-jwt");
        when(jwtUtil.getTokenValidityInSeconds()).thenReturn(1800L);
        when(refreshTokenService.createRefreshToken("a@example.com")).thenReturn("refresh-raw");

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("123456");

        mockMvc
            .perform(
                post("/api/v1/auth/verify-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").value("access-jwt"))
            .andExpect(jsonPath("$.refreshToken").value("refresh-raw"))
            .andExpect(jsonPath("$.expiresIn").value(1800))
            .andExpect(jsonPath("$.user.id").value(42))
            .andExpect(jsonPath("$.user.memberId").value(1234))
            .andExpect(jsonPath("$.user.email").value("a@example.com"))
            .andExpect(jsonPath("$.user.name").value("Nguyen Van A"))
            .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
            .andExpect(jsonPath("$.user.qrCode").value("opaque-token-xyz"));
    }

    @Test
    void verifyOtp_InvalidOtp_Returns400InvalidOtp() throws Exception {
        when(otpVerificationService.verifyOtp(any(VerifyOtpRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_OTP)
        );

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("999999");

        mockMvc
            .perform(post("/api/auth/verify-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_OTP));
    }

    @Test
    void verifyOtp_AttemptsExceeded_Returns429OtpAttemptsExceeded() throws Exception {
        when(otpVerificationService.verifyOtp(any(VerifyOtpRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorConstants.OTP_ATTEMPTS_EXCEEDED)
        );

        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("a@example.com");
        request.setOtp("999999");

        mockMvc
            .perform(
                post("/api/v1/auth/verify-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.OTP_ATTEMPTS_EXCEEDED));
    }

    @Test
    void verifyOtp_BlankFields_Returns400ValidationError() throws Exception {
        VerifyOtpRequestDTO request = new VerifyOtpRequestDTO();
        request.setEmail("invalid");
        request.setOtp("   ");

        mockMvc
            .perform(
                post("/api/v1/auth/verify-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(otpVerificationService);
    }

    @Test
    void resendOtp_ValidPendingRegistration_Returns200() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("a@example.com")).thenReturn(Optional.empty());
        doNothing().when(otpVerificationService).resendOtp("a@example.com");

        ResendOtpRequestDTO request = new ResendOtpRequestDTO("a@example.com");

        mockMvc
            .perform(
                post("/api/v1/auth/resend-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("OTP sent successfully. Please check your email."))
            .andExpect(jsonPath("$.expiresInSeconds").value(300));
    }

    @Test
    void resendOtp_NoPendingRegistration_Returns404NoPendingRegistration() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("a@example.com")).thenReturn(Optional.empty());
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.NO_PENDING_REGISTRATION))
            .when(otpVerificationService)
            .resendOtp("a@example.com");

        ResendOtpRequestDTO request = new ResendOtpRequestDTO("a@example.com");

        mockMvc
            .perform(post("/api/auth/resend-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NO_PENDING_REGISTRATION));
    }

    @Test
    void resendOtp_CooldownActive_Returns429TooManyRequests() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("a@example.com")).thenReturn(Optional.empty());
        doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorConstants.TOO_MANY_REQUESTS))
            .when(otpVerificationService)
            .resendOtp("a@example.com");

        ResendOtpRequestDTO request = new ResendOtpRequestDTO("a@example.com");

        mockMvc
            .perform(
                post("/api/v1/auth/resend-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.TOO_MANY_REQUESTS));
    }

    @Test
    void resendOtp_AlreadyRegisteredEmail_Returns409EmailExists() throws Exception {
        when(userAccountRepository.findOneByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(new UserAccount()));

        ResendOtpRequestDTO request = new ResendOtpRequestDTO("a@example.com");

        mockMvc
            .perform(
                post("/api/v1/auth/resend-otp").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.EMAIL_EXISTS));

        verifyNoInteractions(otpVerificationService);
    }

    @Test
    void refresh_ValidToken_Returns200WithRotatedTokens() throws Exception {
        LoginResponseDTO response = LoginResponseDTO.builder()
            .accessToken("new-access")
            .refreshToken("new-refresh")
            .expiresIn(1800)
            .role(Role.CUSTOMER)
            .build();
        when(refreshTokenService.verifyRefreshToken("old-refresh")).thenReturn(response);

        mockMvc
            .perform(
                post("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new ExchangeTokenRequestDTO("old-refresh")))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").value("new-access"))
            .andExpect(jsonPath("$.refreshToken").value("new-refresh"))
            .andExpect(jsonPath("$.expiresIn").value(1800))
            .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void refresh_InvalidToken_Returns401InvalidRefreshToken() throws Exception {
        when(refreshTokenService.verifyRefreshToken("bad-refresh")).thenThrow(new InvalidTokenException());

        mockMvc
            .perform(
                post("/api/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new ExchangeTokenRequestDTO("bad-refresh")))
            )
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_REFRESH_TOKEN));
    }

    @Test
    void refresh_LockedAccount_Returns403AccountLocked() throws Exception {
        when(refreshTokenService.verifyRefreshToken("refresh-locked")).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.ACCOUNT_LOCKED)
        );

        mockMvc
            .perform(
                post("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new ExchangeTokenRequestDTO("refresh-locked")))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.ACCOUNT_LOCKED));
    }

    @Test
    void refresh_InactiveStore_Returns403StoreInactive() throws Exception {
        when(refreshTokenService.verifyRefreshToken("refresh-inactive-store")).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE)
        );

        mockMvc
            .perform(
                post("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new ExchangeTokenRequestDTO("refresh-inactive-store")))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_INACTIVE));
    }

    @Test
    void logout_ValidRequest_Returns204() throws Exception {
        doNothing().when(refreshTokenService).logout("refresh-raw", true, "Bearer access-jwt");

        mockMvc
            .perform(
                post("/api/v1/auth/logout")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer access-jwt")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new LogoutRequestDTO("refresh-raw", true)))
            )
            .andExpect(status().isNoContent());

        verify(refreshTokenService).logout("refresh-raw", true, "Bearer access-jwt");
    }

    @Test
    void logout_MissingRefreshToken_Returns400ValidationError() throws Exception {
        mockMvc
            .perform(
                post("/api/auth/logout")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new LogoutRequestDTO("   ", false)))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(refreshTokenService);
    }

    @Test
    void logout_TokenOwnerMismatch_Returns403TokenOwnerMismatch() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.TOKEN_OWNER_MISMATCH))
            .when(refreshTokenService)
            .logout(eq("refresh-raw"), eq(false), eq("Bearer other-jwt"));

        mockMvc
            .perform(
                post("/api/v1/auth/logout")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer other-jwt")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new LogoutRequestDTO("refresh-raw", false)))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.TOKEN_OWNER_MISMATCH));
    }
}
