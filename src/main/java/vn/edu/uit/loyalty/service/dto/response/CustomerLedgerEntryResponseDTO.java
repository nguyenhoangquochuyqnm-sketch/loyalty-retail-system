package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CustomerLedgerEntryResponseDTO(
    Long id,
    LedgerEntryType entryType,
    Integer pointsDelta,
    Instant expiresAt,
    String invoiceNo,
    String voucherCode,
    Instant createdAt
) implements Serializable {
    public static CustomerLedgerEntryResponseDTO fromEntity(Ledger ledger) {
        String invoiceNo = ledger.getInvoice() != null ? ledger.getInvoice().getInvoiceNo() : null;
        String voucherCode =
            ledger.getVoucher() != null && ledger.getVoucher().getCode() != null ? ledger.getVoucher().getCode().toString() : null;
        return new CustomerLedgerEntryResponseDTO(
            ledger.getId(),
            ledger.getEntryType(),
            ledger.getPointsDelta(),
            ledger.getExpiresAt(),
            invoiceNo,
            voucherCode,
            ledger.getCreatedAt()
        );
    }
}
