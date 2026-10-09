package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/**
 * A DTO for regestation
 */
@Getter
@Setter
public class RegistationDTO {

    @NotNull
    @Email
    private String email;

    @NotNull
    @Size(min = 4, max = 100)
    private String password;

    @NotNull
    private String name;

    // prettier-ignore
    @Override
    public String toString() {
        return "RegistationDTO{" +
                "email='" + email + '\'' +
                ", password='" + password + '\'' +
                ", name='" + name + '\'' +
                "}";
    }
}
