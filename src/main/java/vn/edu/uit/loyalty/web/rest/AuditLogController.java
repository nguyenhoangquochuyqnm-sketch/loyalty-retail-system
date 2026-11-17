package vn.edu.uit.loyalty.web.rest;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.AuditLogService;
import vn.edu.uit.loyalty.service.dto.response.AuditLogResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;

@RestController
@RequestMapping({ "/api/v1/audit-logs", "/api/audit-logs" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class AuditLogController {

    private static final Logger LOG = LoggerFactory.getLogger(AuditLogController.class);

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping({ "", "/" })
    public ResponseEntity<PageResponseDTO<AuditLogResponseDTO>> getAuditLogs(
        @RequestParam(required = false) @Nullable Long actorId,
        @RequestParam(required = false) @Nullable String action,
        @RequestParam(required = false) @Nullable String entityType,
        @RequestParam(required = false) @Nullable Long entityId,
        @RequestParam(required = false) @Nullable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @Nullable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug(
            "REST request to get AuditLogs - actorId: {}, action: {}, entityType: {}, entityId: {}, from: {}, to: {}, page: {}, size: {}",
            actorId,
            action,
            entityType,
            entityId,
            from,
            to,
            page,
            size
        );
        return ResponseEntity.ok(auditLogService.getAuditLogs(actorId, action, entityType, entityId, from, to, page, size));
    }
}
