package vn.edu.uit.loyalty.service.dto.response;

import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.Role;

@Getter
@Setter
public class LoginResponseDTO {

    private String accessToken;
    private String refreshToken;
    private Integer expiresIn;
    private Role role;

    public LoginResponseDTO() {
        super();
    }
}
