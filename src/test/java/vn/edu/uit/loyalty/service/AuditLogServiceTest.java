package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.service.dto.response.AuditLogResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    @SuppressWarnings("unchecked")
    void getAuditLogs_NoFilters_ReturnsNewestFirstWithParsedJsonAndPlainValues() {
        UserAccount admin = UserAccount.builder().id(3L).name("Admin One").build();
        Instant ts1 = Instant.parse("2026-10-05T09:00:00Z");
        Instant ts2 = Instant.parse("2026-10-04T08:00:00Z");

        AuditLog jsonLog = AuditLog.builder()
            .id(9001L)
            .actor(admin)
            .action("TIER_UPDATED")
            .entityType("MEMBERSHIP_TIER")
            .entityId(2L)
            .reason(null)
            .oldValue("{\"threshold\":5000000}")
            .newValue("{\"threshold\":6000000}")
            .createdAt(ts1)
            .build();

        AuditLog systemStringLog = AuditLog.builder()
            .id(9000L)
            .actor(null)
            .action("SYSTEM_CONFIG_UPDATED")
            .entityType("SYSTEM_CONFIG")
            .entityId(1L)
            .reason("Manual adjustment")
            .oldValue("15")
            .newValue("{broken-json")
            .createdAt(ts2)
            .build();

        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<AuditLog> page = new PageImpl<>(List.of(jsonLog, systemStringLog), expectedPageable, 2);
        when(auditLogRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(page);

        PageResponseDTO<AuditLogResponseDTO> result = auditLogService.getAuditLogs(null, null, null, null, null, null, 1, 20);

        assertThat(result.data()).hasSize(2);
        AuditLogResponseDTO first = result.data().get(0);
        assertThat(first.id()).isEqualTo(9001L);
        assertThat(first.actorId()).isEqualTo(3L);
        assertThat(first.actorName()).isEqualTo("Admin One");
        assertThat(first.action()).isEqualTo("TIER_UPDATED");
        assertThat(first.entityType()).isEqualTo("MEMBERSHIP_TIER");
        assertThat(first.entityId()).isEqualTo(2L);
        assertThat(first.reason()).isNull();
        assertThat(first.oldValue()).isEqualTo(Map.of("threshold", 5000000));
        assertThat(first.newValue()).isEqualTo(Map.of("threshold", 6000000));
        assertThat(first.createdAt()).isEqualTo(ts1);

        AuditLogResponseDTO second = result.data().get(1);
        assertThat(second.id()).isEqualTo(9000L);
        assertThat(second.actorId()).isNull();
        assertThat(second.actorName()).isNull();
        assertThat(second.reason()).isEqualTo("Manual adjustment");
        assertThat(second.oldValue()).isEqualTo("15");
        assertThat(second.newValue()).isEqualTo("{broken-json");

        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(20);
        assertThat(result.pagination().totalElements()).isEqualTo(2);
        assertThat(result.pagination().totalPages()).isEqualTo(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAuditLogs_ClampsPageAndSizeBounds() {
        Pageable expectedPageable = PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        when(auditLogRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(Page.empty(expectedPageable));

        PageResponseDTO<AuditLogResponseDTO> result = auditLogService.getAuditLogs(null, null, null, null, null, null, 0, 500);

        assertThat(result.data()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(100);
        verify(auditLogRepository).findAll(any(Specification.class), eq(expectedPageable));
    }

    @Test
    void getAuditLogs_FromAfterTo_ThrowsInvalidDateRange() {
        LocalDate from = LocalDate.of(2026, 10, 10);
        LocalDate to = LocalDate.of(2026, 10, 5);

        assertThatThrownBy(() -> auditLogService.getAuditLogs(null, null, null, null, from, to, 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_DATE_RANGE);
            });

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAuditLogs_WithAllFilters_BuildsSpecificationPredicates() {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 5);
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        when(auditLogRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(Page.empty(expectedPageable));

        auditLogService.getAuditLogs(3L, " tier_updated ", " membership_tier ", 2L, from, to, 1, 20);

        ArgumentCaptor<Specification<AuditLog>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(auditLogRepository).findAll(specCaptor.capture(), eq(expectedPageable));

        Root<AuditLog> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<Object> actorPath = mock(Path.class);
        Path<Object> actorIdPath = mock(Path.class);
        Path<String> actionPath = mock(Path.class);
        Path<String> entityTypePath = mock(Path.class);
        Path<Object> entityIdPath = mock(Path.class);
        Path<Instant> createdAtPath = mock(Path.class);

        Expression<String> upperAction = mock(Expression.class);
        Expression<String> upperEntityType = mock(Expression.class);

        when(root.get("actor")).thenReturn(actorPath);
        when(actorPath.get("id")).thenReturn(actorIdPath);
        when(root.<String>get("action")).thenReturn(actionPath);
        when(root.<String>get("entityType")).thenReturn(entityTypePath);
        when(root.get("entityId")).thenReturn(entityIdPath);
        when(root.<Instant>get("createdAt")).thenReturn(createdAtPath);

        when(cb.upper(actionPath)).thenReturn(upperAction);
        when(cb.upper(entityTypePath)).thenReturn(upperEntityType);

        Predicate pActor = mock(Predicate.class);
        Predicate pAction = mock(Predicate.class);
        Predicate pEntityType = mock(Predicate.class);
        Predicate pEntityId = mock(Predicate.class);
        Predicate pFrom = mock(Predicate.class);
        Predicate pTo = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);

        Instant expectedStart = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant expectedEnd = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        when(cb.equal(actorIdPath, 3L)).thenReturn(pActor);
        when(cb.equal(upperAction, "TIER_UPDATED")).thenReturn(pAction);
        when(cb.equal(upperEntityType, "MEMBERSHIP_TIER")).thenReturn(pEntityType);
        when(cb.equal(entityIdPath, 2L)).thenReturn(pEntityId);
        when(cb.greaterThanOrEqualTo(createdAtPath, expectedStart)).thenReturn(pFrom);
        when(cb.lessThan(createdAtPath, expectedEnd)).thenReturn(pTo);
        when(cb.and(any(Predicate[].class))).thenReturn(combined);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isEqualTo(combined);
        verify(cb).equal(actorIdPath, 3L);
        verify(cb).equal(upperAction, "TIER_UPDATED");
        verify(cb).equal(upperEntityType, "MEMBERSHIP_TIER");
        verify(cb).equal(entityIdPath, 2L);
        verify(cb).greaterThanOrEqualTo(createdAtPath, expectedStart);
        verify(cb).lessThan(createdAtPath, expectedEnd);
    }
}
