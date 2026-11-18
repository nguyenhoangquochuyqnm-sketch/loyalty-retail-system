package vn.edu.uit.loyalty.config;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import tech.jhipster.config.JHipsterProperties;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.uit.loyalty.security.*;
import vn.edu.uit.loyalty.web.filter.SpaWebFilter;

@Configuration
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfiguration {

    private final JHipsterProperties jHipsterProperties;

    private final AccountStatusChecker accountStatusChecker;

    private final JsonMapper jsonMapper;

    public SecurityConfiguration(JHipsterProperties jHipsterProperties, AccountStatusChecker accountStatusChecker, JsonMapper jsonMapper) {
        this.jHipsterProperties = jHipsterProperties;
        this.accountStatusChecker = accountStatusChecker;
        this.jsonMapper = jsonMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();

            // 1. Map 'role' claim (e.g. ADMIN -> ROLE_ADMIN, CASHIER -> ROLE_CASHIER)
            Object roleClaim = jwt.getClaim("role");
            if (roleClaim != null) {
                String roleStr = roleClaim.toString();
                if (!roleStr.startsWith("ROLE_")) {
                    roleStr = "ROLE_" + roleStr;
                }
                authorities.add(new SimpleGrantedAuthority(roleStr));
            }

            return authorities;
        });
        return jwtAuthenticationConverter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();

        http.cors(withDefaults())
            .csrf(csrf -> csrf.disable())
            .addFilterAfter(new SpaWebFilter(), BasicAuthenticationFilter.class)
            // Per-request account/store status check (API spec, "Per-request checks"): runs once the JWT is authenticated
            .addFilterAfter(new AccountStatusFilter(accountStatusChecker, jsonMapper), BearerTokenAuthenticationFilter.class)
            .headers(headers ->
                headers
                    .contentSecurityPolicy(csp -> csp.policyDirectives(jHipsterProperties.getSecurity().getContentSecurityPolicy()))
                    .frameOptions(FrameOptionsConfig::sameOrigin)
                    .referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                    .permissionsPolicyHeader(permissions ->
                        permissions.policy(
                            "camera=(), fullscreen=(self), geolocation=(), gyroscope=(), magnetometer=(), microphone=(), midi=(), payment=(), sync-xhr=()"
                        )
                    )
            )
            .authorizeHttpRequests(authz ->
                // prettier-ignore
                authz
                        .requestMatchers("/index.html", "/*.js", "/*.txt", "/*.json", "/*.map", "/*.css").permitAll()
                        .requestMatchers("/*.ico", "/*.png", "/*.svg", "/*.webapp").permitAll()
                        .requestMatchers("/assets/**").permitAll()
                        .requestMatchers("/swagger-ui/**").permitAll()
                        .requestMatchers(
                            HttpMethod.POST,
                            "/api/authenticate",
                            "/api/v1/auth/login",
                            "/api/auth/login",
                            "/api/v1/auth/register",
                            "/api/auth/register",
                            "/api/v1/auth/verify-otp",
                            "/api/auth/verify-otp",
                            "/api/v1/auth/resend-otp",
                            "/api/auth/resend-otp",
                            "/api/v1/auth/refresh",
                            "/api/auth/refresh",
                            "/api/v1/auth/logout",
                            "/api/auth/logout"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/authenticate", "/api/auth/check",
                                "/api/test-authenticate")
                        .permitAll()
                        .requestMatchers("/api/activate").permitAll()
                        .requestMatchers("/api/account/reset-password/init", "/api/auth/reset-password/init")
                        .permitAll()
                        .requestMatchers("/api/account/reset-password/finish", "/api/auth/reset-password/finish")
                        .permitAll()
                        .requestMatchers("/api/admin/**").hasAuthority(AuthoritiesConstants.ADMIN)
                        .requestMatchers("/v3/api-docs/**").permitAll()
                        .requestMatchers("/management/jhiopenapigroups").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers("/management/health").permitAll()
                        .requestMatchers("/management/health/**").permitAll()
                        .requestMatchers("/management/info").permitAll()
                        .requestMatchers("/management/prometheus").permitAll()
                        .requestMatchers("/management/**").hasAuthority(AuthoritiesConstants.ADMIN)
            )
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions ->
                exceptions
                    .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                    .accessDeniedHandler(new BearerTokenAccessDeniedHandler())
            )
            .oauth2ResourceServer(oauth2 ->
                oauth2
                    .bearerTokenResolver(request -> {
                        String uri = request.getRequestURI();
                        if (uri.endsWith("/auth/logout") || uri.endsWith("/auth/refresh")) {
                            return null; // Skip Bearer token authentication filter for logout & refresh
                        }
                        return defaultResolver.resolve(request);
                    })
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
            );
        return http.build();
    }
}
