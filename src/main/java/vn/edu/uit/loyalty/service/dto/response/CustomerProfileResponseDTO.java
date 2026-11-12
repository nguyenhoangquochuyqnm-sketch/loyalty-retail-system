package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Member;

public record CustomerProfileResponseDTO(
    Long id,
    Long memberId,
    String name,
    String email,
    String qrCode,
    String tier,
    Instant memberSince
) implements Serializable {
    public static CustomerProfileResponseDTO fromEntity(Member member) {
        return new CustomerProfileResponseDTO(
            member.getUser().getId(),
            member.getId(),
            member.getUser().getName(),
            member.getUser().getEmail(),
            member.getQrCode(),
            member.getTier().getName(),
            member.getCreatedAt()
        );
    }
}
