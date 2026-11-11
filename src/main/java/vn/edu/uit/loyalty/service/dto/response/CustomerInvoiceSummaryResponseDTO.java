package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Invoice;

public record CustomerInvoiceSummaryResponseDTO(
    Long id,
    String invoiceNo,
    String storeName,
    BigDecimal total,
    int pointsEarned,
    Instant paidAt
) implements Serializable {
    public static CustomerInvoiceSummaryResponseDTO fromEntity(Invoice invoice, int pointsEarned) {
        return new CustomerInvoiceSummaryResponseDTO(
            invoice.getId(),
            invoice.getInvoiceNo(),
            invoice.getStore().getName(),
            invoice.getTotal(),
            pointsEarned,
            invoice.getPaidAt()
        );
    }
}
