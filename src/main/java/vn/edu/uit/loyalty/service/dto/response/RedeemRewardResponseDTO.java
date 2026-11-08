package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record RedeemRewardResponseDTO(
    Long voucherId,
    String voucherCode,
    Instant expiryDate,
    Integer pointsSpent
) implements Serializable {}
