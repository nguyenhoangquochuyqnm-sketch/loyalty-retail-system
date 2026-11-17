package vn.edu.uit.loyalty.service;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.service.dto.request.UpdateSystemConfigRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.SystemConfigItemResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class SystemConfigService {

    private static final Logger LOG = LoggerFactory.getLogger(SystemConfigService.class);

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public DataResponseDTO<SystemConfigItemResponseDTO> getAllConfigs() {
        LOG.debug("Request to get all SystemConfigs");
        List<SystemConfigItemResponseDTO> items = systemConfigRepository
            .findAllByOrderByIdAsc()
            .stream()
            .map(SystemConfigItemResponseDTO::fromEntity)
            .toList();
        return DataResponseDTO.of(items);
    }

    public SystemConfigItemResponseDTO updateConfig(String key, UpdateSystemConfigRequestDTO request) {
        LOG.debug("Request to update SystemConfig : {}", key);

        SystemConfig config = systemConfigRepository
            .findByConfigKeyIgnoreCase(key.trim())
            .orElseThrow(() -> new ResourceNotFoundException("SystemConfig", "key", key));

        String normalizedValue = validateAndNormalizeSysConfigValue(request.value());
        String previousValue = config.getConfigValue();
        Instant now = Instant.now();
        UserAccount actor = SecurityActorUtils.resolveCurrentActor(userAccountRepository);

        config.setConfigValue(normalizedValue);
        config.setUpdatedAt(now);
        config.setUpdatedBy(actor);
        SystemConfig saved = systemConfigRepository.saveAndFlush(config);

        auditLogRepository.save(
            AuditLog.builder()
                .action("SYSTEM_CONFIG_UPDATED")
                .entityType("SYSTEM_CONFIG")
                .entityId(saved.getId())
                .oldValue(previousValue)
                .newValue(saved.getConfigValue())
                .createdAt(now)
                .actor(actor)
                .build()
        );

        return SystemConfigItemResponseDTO.fromEntity(saved);
    }

    private static String validateAndNormalizeSysConfigValue(String rawValue) {
        final int parsed;
        try {
            parsed = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
        if (parsed <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
        return String.valueOf(parsed);
    }
}
