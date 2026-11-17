package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.AuditLogService;
import vn.edu.uit.loyalty.service.dto.response.AuditLogResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class AuditLogControllerTest {

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuditLogController auditLogController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(auditLogController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void classHasAdminPreAuthorizeAnnotation() {
        PreAuthorize annotation = AuditLogController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")");
    }

    @Test
    void getAuditLogs_DefaultParamsOnV1Endpoint_ReturnsPaginatedLogs() throws Exception {
        Instant createdAt = Instant.parse("2026-10-05T09:00:00Z");
        AuditLogResponseDTO item = new AuditLogResponseDTO(
            9001L,
            3L,
            "Admin One",
            "TIER_UPDATED",
            "MEMBERSHIP_TIER",
            2L,
            null,
            Map.of("threshold", 5000000),
            Map.of("threshold", 6000000),
            createdAt
        );
        when(auditLogService.getAuditLogs(null, null, null, null, null, null, 1, 20)).thenReturn(
            PageResponseDTO.of(List.of(item), 1, 20, 1L, 1)
        );

        mockMvc
            .perform(get("/api/v1/audit-logs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(9001))
            .andExpect(jsonPath("$.data[0].actorId").value(3))
            .andExpect(jsonPath("$.data[0].actorName").value("Admin One"))
            .andExpect(jsonPath("$.data[0].action").value("TIER_UPDATED"))
            .andExpect(jsonPath("$.data[0].entityType").value("MEMBERSHIP_TIER"))
            .andExpect(jsonPath("$.data[0].entityId").value(2))
            .andExpect(jsonPath("$.data[0].reason").value(nullValue()))
            .andExpect(jsonPath("$.data[0].oldValue.threshold").value(5000000))
            .andExpect(jsonPath("$.data[0].newValue.threshold").value(6000000))
            .andExpect(jsonPath("$.data[0].createdAt").value("2026-10-05T09:00:00Z"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(auditLogService).getAuditLogs(null, null, null, null, null, null, 1, 20);
    }

    @Test
    void getAuditLogs_OnAliasEndpoint_ReturnsOk() throws Exception {
        when(auditLogService.getAuditLogs(null, null, null, null, null, null, 1, 20)).thenReturn(
            PageResponseDTO.of(List.of(), 1, 20, 0L, 0)
        );

        mockMvc
            .perform(get("/api/audit-logs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(auditLogService).getAuditLogs(null, null, null, null, null, null, 1, 20);
    }

    @Test
    void getAuditLogs_WithAllQueryParams_DelegatesToService() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 5);
        when(auditLogService.getAuditLogs(3L, "TIER_UPDATED", "MEMBERSHIP_TIER", 2L, from, to, 2, 10)).thenReturn(
            PageResponseDTO.of(List.of(), 2, 10, 0L, 0)
        );

        mockMvc
            .perform(
                get("/api/v1/audit-logs")
                    .param("actorId", "3")
                    .param("action", "TIER_UPDATED")
                    .param("entityType", "MEMBERSHIP_TIER")
                    .param("entityId", "2")
                    .param("from", "2026-10-01")
                    .param("to", "2026-10-05")
                    .param("page", "2")
                    .param("size", "10")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10));

        verify(auditLogService).getAuditLogs(3L, "TIER_UPDATED", "MEMBERSHIP_TIER", 2L, from, to, 2, 10);
    }

    @Test
    void getAuditLogs_InvalidDateRange_Returns400() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 10);
        LocalDate to = LocalDate.of(2026, 10, 5);
        when(auditLogService.getAuditLogs(null, null, null, null, from, to, 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE)
        );

        mockMvc
            .perform(get("/api/v1/audit-logs").param("from", "2026-10-10").param("to", "2026-10-05"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_DATE_RANGE));
    }
}
