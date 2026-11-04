package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record InvoiceCancelResponseDTO(Long id, InvoiceStatus status) {}
