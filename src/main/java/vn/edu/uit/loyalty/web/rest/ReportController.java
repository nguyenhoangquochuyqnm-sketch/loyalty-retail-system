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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.ReportService;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportResponseDTO;

@RestController
@RequestMapping({ "/api/v1/reports", "/api/reports" })
@PreAuthorize("hasAnyAuthority(\"" + AuthoritiesConstants.STORE_MANAGER + "\", \"" + AuthoritiesConstants.ADMIN + "\")")
public class ReportController {

    private static final Logger LOG = LoggerFactory.getLogger(ReportController.class);

    @Autowired
    private ReportService reportService;

    @GetMapping("/options")
    public ResponseEntity<ReportOptionsResponseDTO> getReportOptions() {
        LOG.debug("REST request to get Report options");
        return ResponseEntity.ok(reportService.getReportOptions());
    }

    @GetMapping("/{type}")
    public ResponseEntity<ReportResponseDTO> getReport(
        @PathVariable("type") String type,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "DAY") String groupBy,
        @RequestParam(required = false) @Nullable String storeIds
    ) {
        LOG.debug("REST request to get Report - type: {}, from: {}, to: {}, groupBy: {}, storeIds: {}", type, from, to, groupBy, storeIds);
        return ResponseEntity.ok(reportService.getReport(type, from, to, groupBy, storeIds));
    }
}
