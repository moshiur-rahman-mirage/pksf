package loan.backend.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import loan.backend.user.enums.UserRole;

public record UpdateUserRequest(
        @Email @Size(max = 150) String email,
        UserRole role,
        Boolean enabled) {}
