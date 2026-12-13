package com.hacktrack.auth;

import static com.hacktrack.auth.AuthDtos.*;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    public record Success<T>(String message, T data, boolean success) {
        Success(String message, T data) {
            this(message, data, true);
        }
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Success<Profile> register(@Valid @RequestBody Registration body) {
        return new Success<>("Student registered", auth.register(body));
    }

    @PostMapping("/auth/login")
    Success<Tokens> login(@Valid @RequestBody Login body) {
        return new Success<>("Authenticated", auth.login(body));
    }

    @PostMapping("/auth/refresh")
    Success<Tokens> refresh(@Valid @RequestBody Refresh body) {
        return new Success<>("Session refreshed", auth.refresh(body.refreshToken()));
    }

    @PostMapping("/auth/logout")
    Success<?> logout(@AuthenticationPrincipal Jwt jwt) {
        auth.logout(UUID.fromString(jwt.getClaimAsString("sid")));
        return new Success<>("Logged out", Map.of());
    }

    @PutMapping("/users/me")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('STUDENT')")
    Success<Profile> update(@AuthenticationPrincipal Jwt jwt,
                            @Valid @RequestBody com.hacktrack.users.StudentProfile.Update input) {
        return new Success<>("Profile updated", auth.updateStudent(UUID.fromString(jwt.getSubject()), input));
    }

    @GetMapping("/users/me")
    Success<Profile> me(@AuthenticationPrincipal Jwt jwt) {
        return new Success<>("Current user", auth.profile(UUID.fromString(jwt.getSubject())));
    }
}
