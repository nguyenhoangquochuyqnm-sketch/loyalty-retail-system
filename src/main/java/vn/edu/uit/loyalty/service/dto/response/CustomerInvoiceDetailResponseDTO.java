package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record CustomerInvoiceDetailResponseDTO(
    Long id,
    String invoiceNo,
    String storeName,
    Instant paidAt,
    List<ItemDTO> items,
    BigDecimal grossTotal,
    BigDecimal discountAmount,
    VoucherDTO voucher,
    BigDecimal total,
    int pointsEarned
) implements Serializable {
    public record ItemDTO(
        String productName,
        String categoryName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal lineTotal
    ) implements Serializable {
        public static ItemDTO fromEntity(InvoiceItem item) {
            return new ItemDTO(item.getProductName(), item.getCategoryName(), item.getUnitPrice(), item.getQuantity(), item.getLineTotal());
        }
    }

    public record VoucherDTO(String code, DiscountType discountType, BigDecimal discountValue) implements Serializable {
        public static VoucherDTO fromEntity(Voucher voucher) {
            return new VoucherDTO(voucher.getCode().toString(), voucher.getDiscountType(), voucher.getDiscountValue());
        }
    }

    public static CustomerInvoiceDetailResponseDTO fromEntity(Invoice invoice, List<InvoiceItem> items, Voucher voucher, int pointsEarned) {
        List<ItemDTO> itemDTOs = items.stream().map(ItemDTO::fromEntity).toList();
        VoucherDTO voucherDTO = voucher != null ? VoucherDTO.fromEntity(voucher) : null;
        BigDecimal discountAmount = invoice.getDiscountAmount() != null ? invoice.getDiscountAmount() : BigDecimal.ZERO;

        return new CustomerInvoiceDetailResponseDTO(
            invoice.getId(),
            invoice.getInvoiceNo(),
            invoice.getStore().getName(),
            invoice.getPaidAt(),
            itemDTOs,
            invoice.getGrossTotal(),
            discountAmount,
            voucherDTO,
            invoice.getTotal(),
            pointsEarned
        );
    }
}
