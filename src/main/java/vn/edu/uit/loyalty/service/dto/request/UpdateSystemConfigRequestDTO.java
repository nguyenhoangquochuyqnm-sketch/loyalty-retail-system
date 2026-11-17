package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

public record UpdateSystemConfigRequestDTO(@NotBlank(message = "value is required") String value) implements Serializable {}
