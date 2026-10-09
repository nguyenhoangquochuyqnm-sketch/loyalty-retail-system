package vn.edu.uit.loyalty.web.rest;

import static vn.edu.uit.loyalty.security.SecurityUtils.AUTHORITIES_CLAIM;
import static vn.edu.uit.loyalty.security.SecurityUtils.JWT_ALGORITHM;
import static vn.edu.uit.loyalty.security.SecurityUtils.USER_ID_CLAIM;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.DomainUserDetailsService.UserAccountWithId;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.PasswordChangeDTO;
import vn.edu.uit.loyalty.service.dto.RegistationDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;
import vn.edu.uit.loyalty.service.mapper.UserAccountMapper;
import vn.edu.uit.loyalty.web.rest.errors.EmailAlreadyUsedException;
import vn.edu.uit.loyalty.web.rest.errors.InvalidPasswordException;
import vn.edu.uit.loyalty.web.rest.vm.LoginVM;

/**
 * Controller to authenticate users and manage accounts.
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    private final JwtEncoder jwtEncoder;
    private final AuthenticationManagerBuilder authenticationManagerBuilder;
    private final PasswordEncoder passwordEncoder;
    private final UserAccountRepository userAccountRepository;
    private final UserAccountMapper userAccountMapper;

    @Value("${jhipster.security.authentication.jwt.token-validity-in-seconds:0}")
    private long tokenValidityInSeconds;

    @Value("${jhipster.security.authentication.jwt.token-validity-in-seconds-for-remember-me:0}")
    private long tokenValidityInSecondsForRememberMe;

    public AuthController(
        JwtEncoder jwtEncoder,
        AuthenticationManagerBuilder authenticationManagerBuilder,
        PasswordEncoder passwordEncoder,
        UserAccountRepository userAccountRepository,
        UserAccountMapper userAccountMapper
    ) {
        this.jwtEncoder = jwtEncoder;
        this.authenticationManagerBuilder = authenticationManagerBuilder;
        this.passwordEncoder = passwordEncoder;
        this.userAccountRepository = userAccountRepository;
        this.userAccountMapper = userAccountMapper;
    }

    /**
     * Authenticate user and return JWT token.
     */
    @PostMapping({ "/authenticate", "/auth/login" })
    public ResponseEntity<JWTToken> authorize(@Valid @RequestBody LoginVM loginVM) {
        var authenticationToken = new UsernamePasswordAuthenticationToken(loginVM.getUsername(), loginVM.getPassword());

        var authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = this.createToken(authentication, loginVM.isRememberMe());
        var httpHeaders = new HttpHeaders();
        httpHeaders.setBearerAuth(jwt);
        return new ResponseEntity<>(new JWTToken(jwt), httpHeaders, HttpStatus.OK);
    }

    /**
     * Check if the current user is authenticated.
     */
    @GetMapping({ "/authenticate", "/auth/check" })
    public ResponseEntity<Void> isAuthenticated(Principal principal) {
        LOG.debug("REST request to check if the current user is authenticated");
        return ResponseEntity.status(principal == null ? HttpStatus.UNAUTHORIZED : HttpStatus.NO_CONTENT).build();
    }

    /**
     * Register a new user account.
     */
    @PostMapping({ "/register", "/auth/register" })
    @ResponseStatus(HttpStatus.CREATED)
    public void registerAccount(@Valid @RequestBody RegistationDTO registrationDTO) {
        LOG.debug("REST request to register account : {}", registrationDTO.getEmail());

        if (userAccountRepository.findOneByEmailIgnoreCase(registrationDTO.getEmail()).isPresent()) {
            throw new EmailAlreadyUsedException();
        }

        UserAccount userAccount = new UserAccount();
        userAccount.setEmail(registrationDTO.getEmail().toLowerCase());
        userAccount.setPasswordHash(passwordEncoder.encode(registrationDTO.getPassword()));
        userAccount.setName(registrationDTO.getName());
        userAccount.setRole(Role.CUSTOMER);
        userAccount.setStatus(AccountStatus.ACTIVE);
        userAccount.setEmailVerified(false);
        userAccount.setCreatedAt(Instant.now());

        userAccountRepository.save(userAccount);
    }

    /**
     * Get the current logged in user account.
     */
    @GetMapping({ "/account", "/auth/me" })
    public UserAccountDTO getAccount() {
        LOG.debug("REST request to get current account");
        String userLogin = SecurityUtils.getCurrentUserLogin().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current user login not found")
        );

        return userAccountRepository
            .findOneByEmailIgnoreCase(userLogin)
            .map(account -> {
                UserAccountDTO dto = userAccountMapper.toDto(account);
                dto.setPasswordHash(null);
                return dto;
            })
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found"));
    }

    /**
     * Update current user account information.
     */
    @PostMapping({ "/account", "/auth/me" })
    public UserAccountDTO saveAccount(@Valid @RequestBody UserAccountDTO userAccountDTO) {
        LOG.debug("REST request to save current account");
        String userLogin = SecurityUtils.getCurrentUserLogin().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current user login not found")
        );

        UserAccount userAccount = userAccountRepository
            .findOneByEmailIgnoreCase(userLogin)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found"));

        if (userAccountDTO.getEmail() != null && !userAccount.getEmail().equalsIgnoreCase(userAccountDTO.getEmail())) {
            Optional<UserAccount> existing = userAccountRepository.findOneByEmailIgnoreCase(userAccountDTO.getEmail());
            if (existing.isPresent() && !existing.get().getId().equals(userAccount.getId())) {
                throw new EmailAlreadyUsedException();
            }
            userAccount.setEmail(userAccountDTO.getEmail().toLowerCase());
        }

        if (userAccountDTO.getName() != null) {
            userAccount.setName(userAccountDTO.getName());
        }

        userAccount = userAccountRepository.save(userAccount);
        UserAccountDTO result = userAccountMapper.toDto(userAccount);
        result.setPasswordHash(null);
        return result;
    }

    /**
     * Change password for the current user.
     */
    @PostMapping({ "/account/change-password", "/auth/change-password" })
    public void changePassword(@RequestBody PasswordChangeDTO passwordChangeDto) {
        LOG.debug("REST request to change password");

        if (passwordChangeDto.getNewPassword() == null || passwordChangeDto.getNewPassword().length() < 4) {
            throw new InvalidPasswordException();
        }

        String userLogin = SecurityUtils.getCurrentUserLogin().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current user login not found")
        );

        UserAccount userAccount = userAccountRepository
            .findOneByEmailIgnoreCase(userLogin)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found"));

        if (!passwordEncoder.matches(passwordChangeDto.getCurrentPassword(), userAccount.getPasswordHash())) {
            throw new InvalidPasswordException();
        }

        userAccount.setPasswordHash(passwordEncoder.encode(passwordChangeDto.getNewPassword()));
        userAccountRepository.save(userAccount);
    }

    public String createToken(Authentication authentication, boolean rememberMe) {
        String authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.joining(" "));

        var now = Instant.now();
        Instant validity;
        if (rememberMe) {
            validity = now.plus(this.tokenValidityInSecondsForRememberMe, ChronoUnit.SECONDS);
        } else {
            validity = now.plus(this.tokenValidityInSeconds, ChronoUnit.SECONDS);
        }

        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
            .issuedAt(now)
            .expiresAt(validity)
            .subject(authentication.getName())
            .claim(AUTHORITIES_CLAIM, authorities);
        if (authentication.getPrincipal() instanceof UserAccountWithId user) {
            builder.claim(USER_ID_CLAIM, user.getId());
        }

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, builder.build())).getTokenValue();
    }

    /**
     * Object to return as body in JWT Authentication.
     */
    static class JWTToken {

        private String idToken;

        JWTToken(String idToken) {
            this.idToken = idToken;
        }

        @JsonProperty("id_token")
        String getIdToken() {
            return idToken;
        }

        void setIdToken(String idToken) {
            this.idToken = idToken;
        }
    }
}
