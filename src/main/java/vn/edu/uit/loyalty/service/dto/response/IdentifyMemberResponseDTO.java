package vn.edu.uit.loyalty.service.dto.response;

public record IdentifyMemberResponseDTO(Long memberId, String name, String tier, long availablePoints) {}
