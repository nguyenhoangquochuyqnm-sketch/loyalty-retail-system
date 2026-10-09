package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;

/**
 * A DTO for regestation
 */
public class RegistationDTO {

    @NotNull
    @Email
    private String email;

    @NotNull
    @Size(min = 4, max = 100)
    private String password;

    @NotNull
    private String name;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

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
