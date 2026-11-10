package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;

public record MembershipTierStatusResponseDTO(Long id, Boolean isActive) implements Serializable {}
