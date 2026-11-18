package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.service.dto.response.AuditLogResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@Service
@Transactional(readOnly = true)
public class AuditLogService {

    private static final Logger LOG = LoggerFactory.getLogger(AuditLogService.class);
    private static final int MAX_PAGE_SIZE = 100;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private AuditLogRepository auditLogRepository;

    public PageResponseDTO<AuditLogResponseDTO> getAuditLogs(
        @Nullable Long actorId,
        @Nullable String action,
        @Nullable String entityType,
        @Nullable Long entityId,
        @Nullable LocalDate from,
        @Nullable LocalDate to,
        int page,
        int size
    ) {
        LOG.debug(
            "Request to get AuditLogs - actorId: {}, action: {}, entityType: {}, entityId: {}, from: {}, to: {}, page: {}, size: {}",
            actorId,
            action,
            entityType,
            entityId,
            from,
            to,
            page,
            size
        );

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE);
        }

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Specification<AuditLog> spec = buildSpecification(actorId, action, entityType, entityId, from, to);
        Page<AuditLog> logPage = auditLogRepository.findAll(spec, pageable);

        List<AuditLogResponseDTO> items = logPage.getContent().stream().map(AuditLogResponseDTO::fromEntity).toList();
        return PageResponseDTO.of(items, pageNumber, pageSize, logPage.getTotalElements(), logPage.getTotalPages());
    }

    private static Specification<AuditLog> buildSpecification(
        @Nullable Long actorId,
        @Nullable String action,
        @Nullable String entityType,
        @Nullable Long entityId,
        @Nullable LocalDate from,
        @Nullable LocalDate to
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (actorId != null) {
                predicates.add(cb.equal(root.get("actor").get("id"), actorId));
            }
            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase()));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("entityType")), entityType.trim().toUpperCase()));
            }
            if (entityId != null) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (from != null) {
                Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), start));
            }
            if (to != null) {
                Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.lessThan(root.get("createdAt"), end));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
