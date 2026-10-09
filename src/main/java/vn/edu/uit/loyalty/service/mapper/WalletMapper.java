package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.WalletDTO;

/**
 * Mapper for the entity {@link Wallet} and its DTO {@link WalletDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface WalletMapper extends EntityMapper<WalletDTO, Wallet> {
    @Mapping(target = "member", source = "member", qualifiedByName = "memberQrCode")
    WalletDTO toDto(Wallet s);

    @Named("memberQrCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "qrCode", source = "qrCode")
    MemberDTO toDtoMemberQrCode(Member member);
}
