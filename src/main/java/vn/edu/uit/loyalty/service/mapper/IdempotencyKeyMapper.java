package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.service.dto.IdempotencyKeyDTO;
import vn.edu.uit.loyalty.service.dto.MemberDTO;

/**
 * Mapper for the entity {@link IdempotencyKey} and its DTO {@link IdempotencyKeyDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface IdempotencyKeyMapper extends EntityMapper<IdempotencyKeyDTO, IdempotencyKey> {
    @Mapping(target = "member", source = "member", qualifiedByName = "memberQrCode")
    IdempotencyKeyDTO toDto(IdempotencyKey s);

    @Named("memberQrCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "qrCode", source = "qrCode")
    MemberDTO toDtoMemberQrCode(Member member);
}
