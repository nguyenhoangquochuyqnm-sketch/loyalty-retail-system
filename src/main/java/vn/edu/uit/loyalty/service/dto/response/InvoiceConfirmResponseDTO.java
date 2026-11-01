package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record InvoiceConfirmResponseDTO(
    String invoiceNo,
    BigDecimal grossTotal,
    BigDecimal discountAmount,
    BigDecimal totalPaid,
    int pointsEarned,
    String newTier
) {}
