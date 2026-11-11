package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerProfileResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private MemberService memberService;

    private UserAccount user;
    private MembershipTier tier;
    private Member member;
    private Instant memberSince;

    @BeforeEach
    void setUp() {
        memberSince = Instant.parse("2026-01-15T08:00:00Z");

        user = UserAccount.builder()
            .id(42L)
            .name("Nguyen Van A")
            .email("a@example.com")
            .passwordHash("hashed")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .emailVerified(true)
            .createdAt(memberSince)
            .build();

        tier = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(5000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .isActive(true)
            .build();

        member = Member.builder().id(1234L).qrCode("opaque-token-xyz").createdAt(memberSince).user(user).tier(tier).build();
    }

    @Test
    void getCustomerProfile_success_returnsProfileAndQrCode() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));
            when(memberRepository.findWithRelationshipsById(1234L)).thenReturn(Optional.of(member));

            CustomerProfileResponseDTO response = memberService.getCustomerProfile();

            assertThat(response.id()).isEqualTo(42L);
            assertThat(response.memberId()).isEqualTo(1234L);
            assertThat(response.name()).isEqualTo("Nguyen Van A");
            assertThat(response.email()).isEqualTo("a@example.com");
            assertThat(response.qrCode()).isEqualTo("opaque-token-xyz");
            assertThat(response.tier()).isEqualTo("Gold");
            assertThat(response.memberSince()).isEqualTo(memberSince);

            verify(memberRepository).findWithRelationshipsById(1234L);
        }
    }

    @Test
    void getCustomerProfile_missingMemberIdInJwt_throwsUnauthorized() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.getCustomerProfile())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });
        }
    }

    @Test
    void getCustomerProfile_memberNotFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(9999L));
            when(memberRepository.findWithRelationshipsById(9999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.getCustomerProfile()).isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Test
    void identifyMember_successWithWallet_returnsMemberInfo() {
        Wallet wallet = Wallet.builder().id(1L).balanceCache(5200).updatedAt(Instant.now()).member(member).build();
        member.setWallet(wallet);

        when(memberRepository.findByQrCodeWithUserAndTier("opaque-token-xyz")).thenReturn(Optional.of(member));

        IdentifyMemberResponseDTO response = memberService.identifyMember(new IdentifyMemberRequestDTO("  opaque-token-xyz  "));

        assertThat(response.memberId()).isEqualTo(1234L);
        assertThat(response.name()).isEqualTo("Nguyen Van A");
        assertThat(response.tier()).isEqualTo("Gold");
        assertThat(response.availablePoints()).isEqualTo(5200L);
    }

    @Test
    void identifyMember_notActivated_throwsUserNotActivatedException() {
        user.setStatus(AccountStatus.LOCKED);
        when(memberRepository.findByQrCodeWithUserAndTier("opaque-token-xyz")).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> memberService.identifyMember(new IdentifyMemberRequestDTO("opaque-token-xyz"))).isInstanceOf(
            UserNotActivatedException.class
        );
    }
}
