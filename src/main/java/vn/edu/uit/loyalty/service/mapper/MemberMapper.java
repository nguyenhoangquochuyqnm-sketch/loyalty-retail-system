package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;

/**
 * Mapper for the entity {@link Member} and its DTO {@link MemberDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface MemberMapper extends EntityMapper<MemberDTO, Member> {
    @Mapping(target = "user", source = "user", qualifiedByName = "userAccountEmail")
    @Mapping(target = "tier", source = "tier", qualifiedByName = "membershipTierName")
    MemberDTO toDto(Member s);

    @Named("userAccountEmail")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    UserAccountDTO toDtoUserAccountEmail(UserAccount userAccount);

    @Named("membershipTierName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    MembershipTierDTO toDtoMembershipTierName(MembershipTier membershipTier);
}
