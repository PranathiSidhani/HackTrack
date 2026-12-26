package com.hacktrack.config;

import com.hacktrack.auth.AuthErrors;
import com.hacktrack.auth.Sessions;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecretKey signingKey(@Value("${JWT_SECRET}") String secret) {
        byte[] key = Base64.getDecoder().decode(secret);
        if (key.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET requires at least 32 random bytes in Base64");
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> expiry = jwt -> jwt.getExpiresAt() != null
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtIssuerValidator("hacktrack"), new JwtTimestampValidator(Duration.ZERO), expiry));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var cors = new CorsConfiguration();

        cors.setAllowedOrigins(List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "https://hacktrack-amber.vercel.app"));

        cors.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        cors.setAllowedHeaders(List.of(
                "Authorization", "Content-Type"));

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", cors);

        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, Sessions sessions, ObjectMapper mapper)
            throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Credentials are explicit Bearer headers or JSON bodies, never cookies.
                .csrf(csrf -> csrf.disable())
                .logout(logout -> logout.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/colleges", "/api/v1/colleges/{id:[0-9a-fA-F-]+}").permitAll()
                                        .requestMatchers(HttpMethod.POST, "/api/v1/colleges",
                                                        "/api/v1/college-representatives",
                                                        "/api/v1/college-representatives/status",
                                                        "/api/v1/organizer-applications",
                                                        "/api/v1/organizer-applications/status")
                                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register",
                                "/api/v1/auth/login", "/api/v1/auth/refresh",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/webhook").permitAll()
                                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                                        .requestMatchers("/api/v1/organizer-applications/college/**")
                                        .hasRole("COLLEGE_REPRESENTATIVE")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/colleges/*/verify").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/students/*/verify")
                                .hasAnyRole("ADMIN", "COLLEGE_REPRESENTATIVE")
                        .requestMatchers("/api/v1/colleges/me", "/api/v1/colleges/me/**")
                                .hasRole("COLLEGE_REPRESENTATIVE")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resource -> resource
                        .authenticationEntryPoint((req, res, e) -> error(mapper, res, 401))
                        .accessDeniedHandler((req, res, e) -> error(mapper, res, 403))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                            var authorities = sessions.currentRoles(token).stream()
                                    .map(name -> new SimpleGrantedAuthority("ROLE_" + name)).toList();
                            if (authorities.isEmpty()) {
                                throw new InvalidBearerTokenException("Inactive session");
                            }
                            return new JwtAuthenticationToken(token, authorities);
                        })))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, e) -> error(mapper, res, 401))
                        .accessDeniedHandler((req, res, e) -> error(mapper, res, 403)))
                .build();
    }

    private void error(ObjectMapper mapper, HttpServletResponse response, int status) throws IOException {
        response.setStatus(status);
        if (status == 401) response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType("application/json");
        String message = status == 401 ? "Authentication required" : "Access denied";
        mapper.writeValue(response.getOutputStream(), AuthErrors.error(message, Map.of()));
    }
}