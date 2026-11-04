package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO.InvoiceItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO.InvoiceVoucherResponseDTO;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record InvoiceItemUpdateResponseDTO(
    Long id,
    String invoiceNo,
    InvoiceStatus status,
    Long memberId,
    List<InvoiceItemResponseDTO> items,
    BigDecimal grossTotal,
    BigDecimal discountAmount,
    BigDecimal total,
    InvoiceVoucherResponseDTO voucher,
    boolean voucherRemoved,
    String notice
) implements Serializable {
    public static final String VOUCHER_REMOVED_NOTICE = "Voucher removed: invoice no longer meets the minimum amount.";

    public static InvoiceItemUpdateResponseDTO fromEntity(
        Invoice invoice,
        List<InvoiceItem> items,
        Voucher voucher,
        boolean voucherRemoved
    ) {
        InvoiceResponseDTO base = InvoiceResponseDTO.fromEntity(invoice, items, voucher);

        return new InvoiceItemUpdateResponseDTO(
            base.id(),
            base.invoiceNo(),
            base.status(),
            base.memberId(),
            base.items(),
            base.grossTotal(),
            base.discountAmount(),
            base.total(),
            base.voucher(),
            voucherRemoved,
            voucherRemoved ? VOUCHER_REMOVED_NOTICE : null
        );
    }
}
