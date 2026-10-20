package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequestDTO {

    @NotNull
    @Email
    private String email;

    @NotNull
    private String name;

    @NotNull
    @Size(min = 4, max = 100)
    private String password;
}
