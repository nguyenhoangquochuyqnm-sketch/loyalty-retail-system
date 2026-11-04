package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record InvoiceResponseDTO(
    Long id,
    String invoiceNo,
    InvoiceStatus status,
    Long memberId,
    List<InvoiceItemResponseDTO> items,
    BigDecimal grossTotal,
    BigDecimal discountAmount,
    BigDecimal total,
    InvoiceVoucherResponseDTO voucher
) implements Serializable {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record InvoiceItemResponseDTO(
        Long id,
        Long productId,
        String productName,
        String categoryName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal lineTotal
    ) implements Serializable {
        public static InvoiceItemResponseDTO fromEntity(InvoiceItem item) {
            if (item == null) {
                return null;
            }
            Long productId = item.getProduct() != null ? item.getProduct().getId() : null;
            return new InvoiceItemResponseDTO(
                item.getId(),
                productId,
                item.getProductName(),
                item.getCategoryName(),
                round(item.getUnitPrice()),
                item.getQuantity(),
                round(item.getLineTotal())
            );
        }
    }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record InvoiceVoucherResponseDTO(Long id, String code, Instant lockExpiresAt) implements Serializable {
        public static InvoiceVoucherResponseDTO fromEntity(Voucher voucher) {
            if (voucher == null) {
                return null;
            }
            return new InvoiceVoucherResponseDTO(
                voucher.getId(),
                voucher.getCode() != null ? voucher.getCode().toString() : null,
                voucher.getLockExpiresAt()
            );
        }
    }

    public static InvoiceResponseDTO fromEntity(Invoice invoice, List<InvoiceItem> items, Voucher voucher) {
        Long memberId = invoice.getMember() != null ? invoice.getMember().getId() : null;

        List<InvoiceItemResponseDTO> itemDTOs = items != null ? items.stream().map(InvoiceItemResponseDTO::fromEntity).toList() : List.of();

        InvoiceVoucherResponseDTO voucherDTO = voucher != null ? InvoiceVoucherResponseDTO.fromEntity(voucher) : null;

        return new InvoiceResponseDTO(
            invoice.getId(),
            invoice.getInvoiceNo(),
            invoice.getStatus(),
            memberId,
            itemDTOs,
            round(invoice.getGrossTotal()),
            round(invoice.getDiscountAmount()),
            round(invoice.getTotal()),
            voucherDTO
        );
    }

    private static BigDecimal round(BigDecimal value) {
        return value != null ? value.setScale(0, RoundingMode.HALF_UP) : null;
    }
}
