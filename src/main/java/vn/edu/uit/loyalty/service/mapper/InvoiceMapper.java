package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.service.dto.InvoiceDTO;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.StoreDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;

/**
 * Mapper for the entity {@link Invoice} and its DTO {@link InvoiceDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface InvoiceMapper extends EntityMapper<InvoiceDTO, Invoice> {
    @Mapping(target = "member", source = "member", qualifiedByName = "memberQrCode")
    @Mapping(target = "store", source = "store", qualifiedByName = "storeName")
    @Mapping(target = "cashier", source = "cashier", qualifiedByName = "userAccountEmail")
    InvoiceDTO toDto(Invoice s);

    @Named("memberQrCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "qrCode", source = "qrCode")
    MemberDTO toDtoMemberQrCode(Member member);

    @Named("storeName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    StoreDTO toDtoStoreName(Store store);

    @Named("userAccountEmail")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    UserAccountDTO toDtoUserAccountEmail(UserAccount userAccount);
}
