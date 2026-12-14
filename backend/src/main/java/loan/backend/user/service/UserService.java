package loan.backend.user.service;


import loan.backend.common.exception.DuplicateUserException;
import loan.backend.common.exception.UserNotFoundException;
import loan.backend.user.dto.ChangePasswordRequest;
import loan.backend.user.dto.CreateUserRequest;
import loan.backend.user.dto.UpdateUserRequest;
import loan.backend.user.dto.UserResponse;
import loan.backend.user.entity.User;
import loan.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Transactional(readOnly=true)
    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getOrThrow(id));
    }

    public UserResponse create(CreateUserRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByUsername(req.username()))
            throw new DuplicateUserException("Username already taken");
        if (userRepository.existsByEmail(email))
            throw new DuplicateUserException("Email already in use");

        User u = new User();
        u.setUsername(req.username().trim());
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        if (req.role() != null) u.setRole(req.role());
        return UserResponse.from(userRepository.save(u));
    }

    public UserResponse update(Long id, UpdateUserRequest req, String currentUsername) {
        User u = getOrThrow(id);
        boolean self = u.getUsername().equals(currentUsername);

        if (req.email() != null) {
            String email = req.email().trim().toLowerCase();
            if (!email.equals(u.getEmail())) {
                if (userRepository.existsByEmail(email))
                    throw new DuplicateUserException("Email already in use");
                u.setEmail(email);
            }
        }
        if (req.role() != null && req.role() != u.getRole()) {
            if (self) throw new IllegalStateException("You cannot change your own role");
            u.setRole(req.role());
        }
        if (req.enabled() != null && req.enabled() != u.isEnabled()) {
            if (self && !req.enabled()) throw new IllegalStateException("You cannot disable yourself");
            u.setEnabled(req.enabled());
        }
        return UserResponse.from(u);
    }

    public void changePassword(Long id, ChangePasswordRequest req) {
        getOrThrow(id).setPasswordHash(passwordEncoder.encode(req.newPassword()));
    }

    public void disable(Long id, String currentUsername) {
        User u = getOrThrow(id);
        if (u.getUsername().equals(currentUsername))
            throw new IllegalStateException("You cannot disable yourself");
        u.setEnabled(false);
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
    }
}
