package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;

/**
 * Mapper for the entity {@link TierHistory} and its DTO {@link TierHistoryDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TierHistoryMapper extends EntityMapper<TierHistoryDTO, TierHistory> {
    @Mapping(target = "member", source = "member", qualifiedByName = "memberQrCode")
    @Mapping(target = "fromTier", source = "fromTier", qualifiedByName = "membershipTierName")
    @Mapping(target = "toTier", source = "toTier", qualifiedByName = "membershipTierName")
    TierHistoryDTO toDto(TierHistory s);

    @Named("memberQrCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "qrCode", source = "qrCode")
    MemberDTO toDtoMemberQrCode(Member member);

    @Named("membershipTierName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    MembershipTierDTO toDtoMembershipTierName(MembershipTier membershipTier);
}
