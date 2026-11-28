package com.kisanunnati.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * DTO for user registration requests.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password should have at least 8 characters")
    private String password;

    @NotBlank(message = "Phone is required")
    @Size(min = 10, max = 10, message = "Phone should be 10 digits")
    private String phone;

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    private String companyName;

    @NotBlank(message = "Location is required")
    private String location;

    @NotBlank(message = "State is required")
    private String state;

    @NotBlank(message = "Role is required")
    private String role; // FARMER, OWNER, PARTNER
}
