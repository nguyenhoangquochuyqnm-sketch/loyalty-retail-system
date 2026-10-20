package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequestDTO {

    @NotNull
    @Size(min = 1, max = 254)
    private String email;

    @NotNull
    @Size(min = 4, max = 100)
    private String password;

    // prettier-ignore
    @Override
    public String toString() {
        return "LoginVM{" + "email='" + email + '\'' + "password='" + password + '\'' + '}';
    }
}
