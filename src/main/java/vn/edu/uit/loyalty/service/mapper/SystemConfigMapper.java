package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.service.dto.SystemConfigDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;

/**
 * Mapper for the entity {@link SystemConfig} and its DTO {@link SystemConfigDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SystemConfigMapper extends EntityMapper<SystemConfigDTO, SystemConfig> {
    @Mapping(target = "updatedBy", source = "updatedBy", qualifiedByName = "userAccountEmail")
    SystemConfigDTO toDto(SystemConfig s);

    @Named("userAccountEmail")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    UserAccountDTO toDtoUserAccountEmail(UserAccount userAccount);
}
