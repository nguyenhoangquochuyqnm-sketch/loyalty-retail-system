package vn.edu.uit.loyalty.service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.Role;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyOtpResponseDTO {

    private String accessToken;
    private String refreshToken;
    private Long expiresIn;
    private UserResponse user;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserResponse {

        private Long id;
        private Long memberId;
        private String email;
        private String name;
        private Role role;
        private String qrCode;
    }
}
