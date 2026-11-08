package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import java.math.BigDecimal;
import vn.edu.uit.loyalty.domain.MembershipTier;

public record MembershipTierResponseDTO(
    Long id,
    String name,
    Integer rankOrder,
    BigDecimal threshold,
    BigDecimal pointMultiplier,
    Integer evaluationMonths,
    String benefits,
    Boolean isActive,
    Long memberCount,
    Long version
) implements Serializable {
    public static MembershipTierResponseDTO fromEntity(MembershipTier tier, long memberCount) {
        if (tier == null) {
            return null;
        }
        return new MembershipTierResponseDTO(
            tier.getId(),
            tier.getName(),
            tier.getRankOrder(),
            tier.getThreshold() != null ? tier.getThreshold() : BigDecimal.ZERO,
            tier.getPointMultiplier() != null ? tier.getPointMultiplier() : BigDecimal.ZERO,
            tier.getEvaluationMonths(),
            tier.getBenefits(),
            tier.getIsActive(),
            memberCount,
            tier.getVersion() != null ? tier.getVersion() : 0L
        );
    }
}
