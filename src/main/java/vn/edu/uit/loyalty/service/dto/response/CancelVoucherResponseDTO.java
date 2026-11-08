package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

public record CancelVoucherResponseDTO(Long id, VoucherStatus status) implements Serializable {}
