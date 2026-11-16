package vn.edu.uit.loyalty.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class AccountStatusFilterTest {

    private static final Long USER_ID = 20L;

    @Mock
    private AccountStatusChecker accountStatusChecker;

    @Mock
    private FilterChain filterChain;

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/invoices/1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noAuthentication_passesThrough() throws Exception {
        newFilter().doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(accountStatusChecker);
    }

    @Test
    void nonJwtAuthentication_passesThrough() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "pw", List.of()));

        newFilter().doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(accountStatusChecker);
    }

    @Test
    void activeAccount_passesThrough() throws Exception {
        authenticateWithJwt(USER_ID);
        when(accountStatusChecker.check(USER_ID)).thenReturn(Optional.empty());

        newFilter().doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test
    void lockedAccount_returns403AccountLocked() throws Exception {
        authenticateWithJwt(USER_ID);
        when(accountStatusChecker.check(USER_ID)).thenReturn(Optional.of(AccountStatusChecker.ACCOUNT_LOCKED));

        newFilter().doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString()).contains("\"code\":\"ACCOUNT_LOCKED\"").contains("\"message\":\"Account is locked\"");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void inactiveStore_returns403StoreInactive() throws Exception {
        authenticateWithJwt(USER_ID);
        when(accountStatusChecker.check(USER_ID)).thenReturn(Optional.of(AccountStatusChecker.STORE_INACTIVE));

        newFilter().doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"code\":\"STORE_INACTIVE\"");
    }

    @Test
    void unknownAccount_returns401() throws Exception {
        authenticateWithJwt(USER_ID);
        when(accountStatusChecker.check(USER_ID)).thenReturn(Optional.of(AccountStatusChecker.ACCOUNT_NOT_FOUND));

        newFilter().doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"code\":\"UNAUTHORIZED\"");
    }

    @Test
    void tokenWithoutUserId_returns401InvalidToken() throws Exception {
        authenticateWithJwt(null);

        newFilter().doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        verifyNoInteractions(accountStatusChecker);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"code\":\"INVALID_TOKEN\"");
    }

    private AccountStatusFilter newFilter() {
        return new AccountStatusFilter(accountStatusChecker, JsonMapper.builder().build());
    }

    private static void authenticateWithJwt(Long userId) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
            .header("alg", "HS512")
            .subject("cashier@store.com")
            .claim(SecurityUtils.ROLE_CLAIM, "CASHIER")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(1800));
        if (userId != null) {
            builder.claim(SecurityUtils.USER_ID_CLAIM, userId);
        }
        SecurityContextHolder.getContext().setAuthentication(
            new JwtAuthenticationToken(builder.build(), List.of(new SimpleGrantedAuthority(AuthoritiesConstants.CASHIER)))
        );
    }
}
