package loan.backend.auth.controller;


import jakarta.validation.Valid;
import loan.backend.auth.dto.LoginRequest;
import loan.backend.auth.dto.LoginResponse;
import loan.backend.auth.dto.LogoutRequest;
import loan.backend.auth.dto.RefreshTokenRequest;
import loan.backend.auth.service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody LogoutRequest request
    ){
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

}
