package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record DraftInvoiceResponseDTO(
    Long id,
    InvoiceStatus status,
    Long memberId,
    Long storeId,
    List<Object> items,
    BigDecimal grossTotal,
    BigDecimal discountAmount,
    BigDecimal total,
    Object voucher
) {}
