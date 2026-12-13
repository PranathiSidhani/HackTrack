package com.hacktrack.auth;

import java.net.URI;
import java.util.concurrent.*;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Component
class RecoveryMail {
    private static final Logger log = LoggerFactory.getLogger(RecoveryMail.class);
    private final ExecutorService deliveries = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100), Thread.ofPlatform().name("password-recovery").factory());
    private final PasswordRecovery recovery;
    private final JavaMailSender sender;
    private final String from;
    private final String resetUrl;

    RecoveryMail(PasswordRecovery recovery, ObjectProvider<JavaMailSender> sender,
                 @Value("${hacktrack.mail-from:}") String from,
                 @Value("${hacktrack.reset-url:}") String resetUrl) {
        this.recovery = recovery;
        this.sender = sender.getIfAvailable();
        this.from = from;
        this.resetUrl = resetUrl;
        if (!resetUrl.isBlank()) {
            URI url = URI.create(resetUrl);
            if (url.getHost() == null || url.getFragment() != null || url.getUserInfo() != null
                    || !("https".equals(url.getScheme()) || ("http".equals(url.getScheme())
                    && ("127.0.0.1".equals(url.getHost()) || "localhost".equals(url.getHost()))))) {
                throw new IllegalArgumentException("Use HTTPS or a loopback password reset URL");
            }
        }
    }

    void enqueue(String email) {
        if (sender == null || from.isBlank() || resetUrl.isBlank()) throw unavailable();
        try {
            deliveries.execute(() -> deliver(email));
        } catch (RejectedExecutionException ex) {
            throw unavailable();
        }
    }

    void deliver(String email) {
        try {
            String token = recovery.issue(email);
            if (token == null) return;
            var mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(email);
            mail.setSubject("Reset your HackTrack password");
            // Fragments stay out of HTTP request URLs and referrers.
            mail.setText("Open this one-time link within 15 minutes to reset your HackTrack password:\n\n"
                    + resetUrl + "#token=" + token
                    + "\n\nIf you didn't request this, you can ignore this email.");
            sender.send(mail);
        } catch (RuntimeException ex) {
            // Mail exceptions can include the recipient or message body.
            log.error("Password recovery delivery failed ({})", ex.getClass().getSimpleName());
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(SERVICE_UNAVAILABLE, "Password recovery temporarily unavailable.");
    }

    @PreDestroy
    void stop() {
        deliveries.shutdownNow();
    }
}
