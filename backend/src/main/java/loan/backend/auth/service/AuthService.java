package loan.backend.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import loan.backend.auth.dto.LoginRequest;
import loan.backend.auth.dto.LoginResponse;
import loan.backend.auth.dto.RefreshTokenRequest;
import loan.backend.user.entity.User;
import loan.backend.user.repository.UserRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Service
public class AuthService {
    private final LoginAttemptService loginAttemptService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenStore refreshTokenStore;
    private final StringRedisTemplate redisTemplate;

    public AuthService(
            LoginAttemptService loginAttemptService, UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenStore refreshTokenStore, StringRedisTemplate redisTemplate
    ) {
        this.loginAttemptService = loginAttemptService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenStore = refreshTokenStore;
        this.redisTemplate = redisTemplate;
    }

    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        if(loginAttemptService.isLocked(email)){
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Account temporarily locked. Try again in "
                            + loginAttemptService.retryAfterSeconds(email) + " seconds"
            );
        }

        User user = userRepository
                .findByEmail(request.email())
                .orElseThrow(this::unauthorized);

        if (!user.isEnabled()
                || !passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw unauthorized();
        }
        loginAttemptService.reset(email);
        return issueTokenPair(user);
    }

    public LoginResponse refresh(RefreshTokenRequest request) {

        Claims claims;

        try {
            claims = jwtService.parseRefreshToken(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw unauthorized();
        }

        String email = claims.get("email", String.class);
        String oldJti = claims.getId();

        User user = userRepository.findByEmail(email)
                .filter(User::isEnabled)
                .orElseThrow(this::unauthorized);

        if (!user.getUsername().equals(claims.getSubject())) {
            throw unauthorized();
        }

        JwtService.IssuedRefreshToken newRefreshToken =
                jwtService.generateRefreshToken(user);

        String newAccessToken =
                jwtService.generateAccessToken(user);

        boolean rotated = refreshTokenStore.rotate(
                email,
                oldJti,
                newRefreshToken.jti(),
                Duration.ofMillis(jwtService.getRefreshExpirationMs())
        );

        if (!rotated) {
            throw unauthorized();
        }

        return new LoginResponse(
                newAccessToken,
                newRefreshToken.token(),
                "Bearer",
                jwtService.getAccessExpirationMs() / 1000
        );
    }

    private LoginResponse issueTokenPair(User user) {

        String accessToken = jwtService.generateAccessToken(user);

        JwtService.IssuedRefreshToken refreshToken =
                jwtService.generateRefreshToken(user);

        refreshTokenStore.save(
                user.getEmail(),
                refreshToken.jti(),
                Duration.ofMillis(jwtService.getRefreshExpirationMs())
        );

        return new LoginResponse(
                accessToken,
                refreshToken.token(),
                "Bearer",
                jwtService.getAccessExpirationMs() / 1000
        );
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired authentication token"
        );
    }

    public void logout(String refreshToken) {
        Claims claims;

        try {
            // validates signature, expiry, tokenType=refresh, jti and email
            claims = jwtService.parseRefreshToken(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw unauthorized();
        }

        refreshTokenStore.delete(
                claims.get("email", String.class),
                claims.getId()
        );
    }
}