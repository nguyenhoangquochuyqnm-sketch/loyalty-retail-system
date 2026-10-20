package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyOtpRequestDTO {

    @NotNull
    @Email
    private String email;

    @NotNull
    private String otp;

    public VerifyOtpRequestDTO() {
        super();
    }
}
