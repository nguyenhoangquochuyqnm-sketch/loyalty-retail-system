package vn.edu.uit.loyalty.service.mapper;

import java.util.Objects;
import java.util.UUID;
import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;
import vn.edu.uit.loyalty.service.dto.VoucherDTO;
import vn.edu.uit.loyalty.service.dto.WalletDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * Mapper for the entity {@link Ledger} and its DTO {@link LedgerDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface LedgerMapper extends EntityMapper<LedgerDTO, Ledger> {
    @Mapping(target = "wallet", source = "wallet", qualifiedByName = "walletId")
    @Mapping(target = "invoice", source = "invoice", qualifiedByName = "invoiceInvoiceNo")
    @Mapping(target = "voucher", source = "voucher", qualifiedByName = "voucherCode")
    @Mapping(target = "referenceLedger", source = "referenceLedger", qualifiedByName = "ledgerId")
    LedgerDTO toDto(Ledger s);

    @Named("walletId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    WalletDTO toDtoWalletId(Wallet wallet);

    @Named("invoiceInvoiceNo")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "invoiceNo", source = "invoiceNo")
    InvoiceResponseDTO toDtoInvoiceInvoiceNo(Invoice invoice);

    @Named("voucherCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "code", source = "code")
    VoucherDTO toDtoVoucherCode(Voucher voucher);

    @Named("ledgerId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    LedgerDTO toDtoLedgerId(Ledger ledger);

    default String map(UUID value) {
        return Objects.toString(value, null);
    }
}
