package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.annotation.Nullable;
import java.io.Serializable;
import java.time.Instant;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.UserAccount;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record AuditLogResponseDTO(
    Long id,
    @Nullable Long actorId,
    @Nullable String actorName,
    String action,
    String entityType,
    Long entityId,
    @Nullable String reason,
    @Nullable Object oldValue,
    @Nullable Object newValue,
    Instant createdAt
) implements Serializable {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static AuditLogResponseDTO fromEntity(AuditLog log) {
        UserAccount actor = log.getActor();
        Long actorId = actor != null ? actor.getId() : null;
        String actorName = actor != null ? actor.getName() : null;

        return new AuditLogResponseDTO(
            log.getId(),
            actorId,
            actorName,
            log.getAction(),
            log.getEntityType(),
            log.getEntityId(),
            log.getReason(),
            parseJsonOrString(log.getOldValue()),
            parseJsonOrString(log.getNewValue()),
            log.getCreatedAt()
        );
    }

    @Nullable
    private static Object parseJsonOrString(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                return OBJECT_MAPPER.readValue(trimmed, Object.class);
            } catch (JacksonException e) {
                return raw;
            }
        }
        return raw;
    }
}
