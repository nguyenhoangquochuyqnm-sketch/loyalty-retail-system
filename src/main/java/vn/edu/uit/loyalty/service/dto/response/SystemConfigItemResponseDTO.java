package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.SystemConfig;

public record SystemConfigItemResponseDTO(String key, String value) implements Serializable {
    public static SystemConfigItemResponseDTO fromEntity(SystemConfig entity) {
        return new SystemConfigItemResponseDTO(entity.getConfigKey(), entity.getConfigValue());
    }
}
