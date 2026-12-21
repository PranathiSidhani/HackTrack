package com.hacktrack.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
class RecoveryController {
    private final RecoveryMail mail;
    private final PasswordRecovery recovery;
    private final RecoveryLimits limits;

    RecoveryController(RecoveryMail mail, PasswordRecovery recovery, RecoveryLimits limits) {
        this.mail = mail;
        this.recovery = recovery;
        this.limits = limits;
    }

    record Forgot(@NotBlank @Email @Size(max = 255) String email) {
        @Override public String toString() { return "Forgot[redacted]"; }
    }
    record Reset(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Invalid reset link") String token,
                 @NotBlank @Size(min = 12, max = 72) String newPassword) {
        @Override public String toString() { return "Reset[redacted]"; }
    }

    @PostMapping("/forgot-password")
    AuthController.Success<?> forgot(@Valid @RequestBody Forgot body, HttpServletRequest request) {
        String email = body.email().toLowerCase(Locale.ROOT);
        limits.check("forgot:" + request.getRemoteAddr(), 20);
        limits.check("email:" + email, 3);
        mail.enqueue(email);
        return new AuthController.Success<>(
                "If an active account matches that email, a reset link will arrive shortly.", Map.of());
    }

    @PostMapping("/reset-password")
    AuthController.Success<?> reset(@Valid @RequestBody Reset body, HttpServletRequest request) {
        limits.check("reset:" + request.getRemoteAddr(), 30);
        recovery.reset(body.token(), body.newPassword());
        return new AuthController.Success<>("Password updated. Sign in again.", Map.of());
    }
}
