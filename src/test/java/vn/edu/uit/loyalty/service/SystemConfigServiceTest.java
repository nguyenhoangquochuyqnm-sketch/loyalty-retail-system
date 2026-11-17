package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.UpdateSystemConfigRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.SystemConfigItemResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class SystemConfigServiceTest {

    @Mock
    private SystemConfigRepository systemConfigRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private SystemConfigService systemConfigService;

    @Test
    void getAllConfigs_ReturnsOrderedConfigItems() {
        List<SystemConfig> configs = List.of(
            createConfig(1L, "voucher.lockTtlMinutes", "15"),
            createConfig(2L, "points.expiryMonths", "12"),
            createConfig(3L, "invoice.draftTtlMinutes", "120"),
            createConfig(4L, "report.maxRangeDays", "365")
        );
        when(systemConfigRepository.findAllByOrderByIdAsc()).thenReturn(configs);

        DataResponseDTO<SystemConfigItemResponseDTO> response = systemConfigService.getAllConfigs();

        assertThat(response.data()).containsExactly(
            new SystemConfigItemResponseDTO("voucher.lockTtlMinutes", "15"),
            new SystemConfigItemResponseDTO("points.expiryMonths", "12"),
            new SystemConfigItemResponseDTO("invoice.draftTtlMinutes", "120"),
            new SystemConfigItemResponseDTO("report.maxRangeDays", "365")
        );
    }

    @Test
    void updateConfig_ValidPositiveInteger_UpdatesValueAndRecordsAuditLog() {
        SystemConfig existing = createConfig(1L, "voucher.lockTtlMinutes", "15");
        UserAccount admin = UserAccount.builder()
            .id(1L)
            .email("admin@loyalty.local")
            .name("System Admin")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .build();

        when(systemConfigRepository.findByConfigKeyIgnoreCase("voucher.lockTtlMinutes")).thenReturn(Optional.of(existing));
        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(systemConfigRepository.saveAndFlush(existing)).thenReturn(existing);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));

            SystemConfigItemResponseDTO response = systemConfigService.updateConfig(
                "voucher.lockTtlMinutes",
                new UpdateSystemConfigRequestDTO(" 20 ")
            );

            assertThat(response).isEqualTo(new SystemConfigItemResponseDTO("voucher.lockTtlMinutes", "20"));
            assertThat(existing.getConfigValue()).isEqualTo("20");
            assertThat(existing.getUpdatedBy()).isEqualTo(admin);
            assertThat(existing.getUpdatedAt()).isNotNull();

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());

            AuditLog savedLog = logCaptor.getValue();
            assertThat(savedLog.getAction()).isEqualTo("SYSTEM_CONFIG_UPDATED");
            assertThat(savedLog.getEntityType()).isEqualTo("SYSTEM_CONFIG");
            assertThat(savedLog.getEntityId()).isEqualTo(1L);
            assertThat(savedLog.getOldValue()).isEqualTo("15");
            assertThat(savedLog.getNewValue()).isEqualTo("20");
            assertThat(savedLog.getActor()).isEqualTo(admin);
            assertThat(savedLog.getCreatedAt()).isNotNull();
        }
    }

    @Test
    void updateConfig_UnknownKey_ThrowsResourceNotFound() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("unknown.key")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> systemConfigService.updateConfig("unknown.key", new UpdateSystemConfigRequestDTO("20")))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("unknown.key");

        verify(systemConfigRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateConfig_NonNumericValue_ThrowsValidationError() {
        SystemConfig existing = createConfig(1L, "voucher.lockTtlMinutes", "15");
        when(systemConfigRepository.findByConfigKeyIgnoreCase("voucher.lockTtlMinutes")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> systemConfigService.updateConfig("voucher.lockTtlMinutes", new UpdateSystemConfigRequestDTO("abc")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        assertThat(existing.getConfigValue()).isEqualTo("15");
        verify(systemConfigRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateConfig_ZeroOrNegativeValue_ThrowsValidationError() {
        SystemConfig existing = createConfig(4L, "report.maxRangeDays", "365");
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.of(existing));

        for (String invalidValue : List.of("0", "-10")) {
            assertThatThrownBy(() ->
                systemConfigService.updateConfig("report.maxRangeDays", new UpdateSystemConfigRequestDTO(invalidValue))
            )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
                });
        }

        assertThat(existing.getConfigValue()).isEqualTo("365");
        verify(systemConfigRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    private static SystemConfig createConfig(Long id, String key, String value) {
        return SystemConfig.builder().id(id).configKey(key).configValue(value).updatedAt(Instant.parse("2026-10-01T00:00:00Z")).build();
    }
}
