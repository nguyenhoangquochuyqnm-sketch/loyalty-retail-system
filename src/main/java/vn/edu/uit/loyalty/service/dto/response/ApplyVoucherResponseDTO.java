package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApplyVoucherResponseDTO(BigDecimal discountAmount, BigDecimal newTotal, Instant lockExpiresAt, String replacedVoucherCode) {}
