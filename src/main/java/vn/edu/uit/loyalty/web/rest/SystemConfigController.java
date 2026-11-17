package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.SystemConfigService;
import vn.edu.uit.loyalty.service.dto.request.UpdateSystemConfigRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.SystemConfigItemResponseDTO;

@RestController
@RequestMapping({ "/api/v1/system-config", "/api/system-config" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class SystemConfigController {

    private static final Logger LOG = LoggerFactory.getLogger(SystemConfigController.class);

    @Autowired
    private SystemConfigService systemConfigService;

    @GetMapping({ "", "/" })
    public ResponseEntity<DataResponseDTO<SystemConfigItemResponseDTO>> getAllConfigs() {
        LOG.debug("REST request to get all SystemConfigs");
        return ResponseEntity.ok(systemConfigService.getAllConfigs());
    }

    @PutMapping("/{key}")
    public ResponseEntity<SystemConfigItemResponseDTO> updateConfig(
        @PathVariable("key") String key,
        @Valid @RequestBody UpdateSystemConfigRequestDTO request
    ) {
        LOG.debug("REST request to update SystemConfig : {}", key);
        return ResponseEntity.ok(systemConfigService.updateConfig(key, request));
    }
}
