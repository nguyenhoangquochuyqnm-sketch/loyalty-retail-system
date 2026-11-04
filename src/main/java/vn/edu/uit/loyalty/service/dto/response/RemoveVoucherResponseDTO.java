package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record RemoveVoucherResponseDTO(String message, BigDecimal discountAmount, BigDecimal newTotal) {
    public RemoveVoucherResponseDTO(BigDecimal discountAmount, BigDecimal newTotal) {
        this("Voucher released", discountAmount, newTotal);
    }
}
