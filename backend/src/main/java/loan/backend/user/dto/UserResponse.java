package loan.backend.user.dto;

import loan.backend.user.entity.User;
import loan.backend.user.enums.UserRole;

public record UserResponse(Long id, String username, String email, UserRole role, boolean enabled) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole(), u.isEnabled());
    }
}