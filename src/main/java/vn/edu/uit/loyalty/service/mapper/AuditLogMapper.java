package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.service.dto.AuditLogDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;

/**
 * Mapper for the entity {@link AuditLog} and its DTO {@link AuditLogDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AuditLogMapper extends EntityMapper<AuditLogDTO, AuditLog> {
    @Mapping(target = "actor", source = "actor", qualifiedByName = "userAccountEmail")
    AuditLogDTO toDto(AuditLog s);

    @Named("userAccountEmail")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    UserAccountDTO toDtoUserAccountEmail(UserAccount userAccount);
}
