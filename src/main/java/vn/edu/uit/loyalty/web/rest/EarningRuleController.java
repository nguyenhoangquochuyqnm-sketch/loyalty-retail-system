package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.EarningRuleService;
import vn.edu.uit.loyalty.service.dto.request.CreateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;

@RestController
@RequestMapping({ "/api/v1/earning-rules", "/api/earning-rules" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class EarningRuleController {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleController.class);

    @Autowired
    private EarningRuleService earningRuleService;

    @GetMapping({ "", "/" })
    public ResponseEntity<PageResponseDTO<EarningRuleResponseDTO>> getEarningRules(
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get EarningRules - status: {}, page: {}, size: {}", status, page, size);
        return ResponseEntity.ok(earningRuleService.getEarningRules(status, page, size));
    }

    @PostMapping({ "", "/" })
    public ResponseEntity<EarningRuleResponseDTO> createEarningRule(@Valid @RequestBody CreateEarningRuleRequestDTO request) {
        LOG.debug("REST request to create EarningRule : {}", request);
        return ResponseEntity.status(HttpStatus.CREATED).body(earningRuleService.createEarningRule(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EarningRuleResponseDTO> updateEarningRule(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateEarningRuleRequestDTO request
    ) {
        LOG.debug("REST request to update EarningRule : {}, {}", id, request);
        return ResponseEntity.ok(earningRuleService.updateEarningRule(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<EarningRuleStatusResponseDTO> updateEarningRuleStatus(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateEarningRuleStatusRequestDTO request
    ) {
        LOG.debug("REST request to update EarningRule status : {}, {}", id, request);
        return ResponseEntity.ok(earningRuleService.updateEarningRuleStatus(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEarningRule(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete EarningRule : {}", id);
        earningRuleService.deleteEarningRule(id);
        return ResponseEntity.noContent().build();
    }
}
