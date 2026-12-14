package loan.backend.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import loan.backend.user.enums.UserRole;

public record CreateUserRequest(
        @NotBlank @Size(min=3,max=20) String username,
        @NotBlank @Email @Size(max=150) String email,
        @NotBlank @Size(min =8, max=72) String password,
        UserRole role

) {
}


