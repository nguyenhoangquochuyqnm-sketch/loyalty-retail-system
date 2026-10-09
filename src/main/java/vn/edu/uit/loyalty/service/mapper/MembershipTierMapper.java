package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;

/**
 * Mapper for the entity {@link MembershipTier} and its DTO {@link MembershipTierDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface MembershipTierMapper extends EntityMapper<MembershipTierDTO, MembershipTier> {}
