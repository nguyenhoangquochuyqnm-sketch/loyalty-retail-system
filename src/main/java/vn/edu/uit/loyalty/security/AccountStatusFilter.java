package vn.edu.uit.loyalty.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.uit.loyalty.security.AccountStatusChecker.Violation;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.StandardErrorResponse;

/**
 * Rejects requests whose access token belongs to a locked account, or to store staff of an inactive store.
 *
 * <p>Runs right after the bearer token has been authenticated. Requests without a JWT authentication
 * (public endpoints, {@code /auth/logout}, {@code /auth/refresh}) pass through untouched, so a locked user
 * can still log out.
 *
 * <p>Not a Spring bean on purpose: it is added to the security filter chain only, never to the servlet container.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    static final Violation MISSING_USER_ID = new Violation(
        HttpStatus.UNAUTHORIZED,
        ErrorConstants.INVALID_TOKEN,
        "Access token does not contain a userId claim"
    );

    private final AccountStatusChecker accountStatusChecker;
    private final JsonMapper jsonMapper;

    public AccountStatusFilter(AccountStatusChecker accountStatusChecker, JsonMapper jsonMapper) {
        this.accountStatusChecker = accountStatusChecker;
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<Violation> violation = extractUserId(jwtAuthentication.getToken())
            .map(accountStatusChecker::check)
            .orElseGet(() -> Optional.of(MISSING_USER_ID));

        if (violation.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }
        reject(response, violation.orElseThrow());
    }

    private static Optional<Long> extractUserId(Jwt jwt) {
        Object claim = jwt.getClaim(SecurityUtils.USER_ID_CLAIM);
        return claim instanceof Number number ? Optional.of(number.longValue()) : Optional.empty();
    }

    private void reject(HttpServletResponse response, Violation violation) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(violation.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(), StandardErrorResponse.of(violation.code(), violation.message()));
    }
}
