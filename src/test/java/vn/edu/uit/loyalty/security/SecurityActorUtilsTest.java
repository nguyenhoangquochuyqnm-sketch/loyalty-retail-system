package vn.edu.uit.loyalty.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class SecurityActorUtilsTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Test
    void resolveCurrentActor_UserIdPresentAndFound_ReturnsAccountWithoutEmailLookup() {
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.local").build();
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            UserAccount result = SecurityActorUtils.resolveCurrentActor(userAccountRepository);

            assertThat(result).isSameAs(actor);
            verify(userAccountRepository).findById(99L);
            verify(userAccountRepository, never()).findOneByEmailIgnoreCase(any());
        }
    }

    @Test
    void resolveCurrentActor_UserIdMissing_FallsBackToLoginEmail() {
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.local").build();
        when(userAccountRepository.findOneByEmailIgnoreCase("admin@loyalty.local")).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.of("admin@loyalty.local"));

            UserAccount result = SecurityActorUtils.resolveCurrentActor(userAccountRepository);

            assertThat(result).isSameAs(actor);
            verify(userAccountRepository, never()).findById(any());
            verify(userAccountRepository).findOneByEmailIgnoreCase("admin@loyalty.local");
        }
    }

    @Test
    void resolveCurrentActor_NeitherUserIdNorLoginResolves_ReturnsNull() {
        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            UserAccount result = SecurityActorUtils.resolveCurrentActor(userAccountRepository);

            assertThat(result).isNull();
            verifyNoInteractions(userAccountRepository);
        }
    }
}
