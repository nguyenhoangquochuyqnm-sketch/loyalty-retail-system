package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.RewardDTO;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;
import vn.edu.uit.loyalty.service.dto.VoucherDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * Mapper for the entity {@link Voucher} and its DTO {@link VoucherDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface VoucherMapper extends EntityMapper<VoucherDTO, Voucher> {
    @Mapping(target = "reward", source = "reward", qualifiedByName = "rewardName")
    @Mapping(target = "member", source = "member", qualifiedByName = "memberQrCode")
    @Mapping(target = "invoice", source = "invoice", qualifiedByName = "invoiceInvoiceNo")
    @Mapping(target = "cancelledBy", source = "cancelledBy", qualifiedByName = "userAccountEmail")
    VoucherDTO toDto(Voucher s);

    @Named("rewardName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    RewardDTO toDtoRewardName(Reward reward);

    @Named("memberQrCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "qrCode", source = "qrCode")
    MemberDTO toDtoMemberQrCode(Member member);

    @Named("invoiceInvoiceNo")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "invoiceNo", source = "invoiceNo")
    InvoiceResponseDTO toDtoInvoiceInvoiceNo(Invoice invoice);

    @Named("userAccountEmail")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "email")
    UserAccountDTO toDtoUserAccountEmail(UserAccount userAccount);
}
