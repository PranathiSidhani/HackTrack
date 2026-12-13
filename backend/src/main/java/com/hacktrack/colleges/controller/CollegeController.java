package com.hacktrack.colleges.controller;

import static com.hacktrack.colleges.CollegeData.*;
import com.hacktrack.auth.AuthDtos.Login;
import com.hacktrack.colleges.CollegeService;
import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class CollegeController {
    private final CollegeService service;
    public record Result<T>(boolean success, String message, T data) {
        Result(T data) { this(true, "Request successful", data); }
    }

    private UUID user(JwtAuthenticationToken jwt) {
        return UUID.fromString(jwt.getToken().getSubject());
    }

    @PostMapping("/colleges")
    @ResponseStatus(HttpStatus.CREATED)
    Result<Status> register(@Valid @RequestBody Registration body) {
        return new Result<>(service.register(body));
    }

    @PostMapping("/college-representatives")
    @ResponseStatus(HttpStatus.CREATED)
    Result<Status> request(@Valid @RequestBody Application body) {
        return new Result<>(service.request(body));
    }

    @PostMapping("/college-representatives/status")
    Result<Status> status(@Valid @RequestBody Login body) {
        return new Result<>(service.status(body));
    }

    @GetMapping("/colleges/me")
    Result<Details> mine(JwtAuthenticationToken jwt) {
        return new Result<>(service.mine(user(jwt)));
    }

    @PutMapping("/colleges/me")
    Result<Details> update(JwtAuthenticationToken jwt, @Valid @RequestBody Contact body) {
        return new Result<>(service.update(user(jwt), body));
    }

    @GetMapping("/colleges/me/departments")
    Result<List<DepartmentView>> departments(JwtAuthenticationToken jwt) {
        return new Result<>(service.mine(user(jwt)).departments());
    }

    @PostMapping("/colleges/me/departments")
    @ResponseStatus(HttpStatus.CREATED)
    Result<DepartmentView> create(JwtAuthenticationToken jwt, @Valid @RequestBody DepartmentInput body) {
        return new Result<>(service.saveDepartment(user(jwt), null, body));
    }

    @PutMapping("/colleges/me/departments/{id}")
    Result<DepartmentView> change(JwtAuthenticationToken jwt, @PathVariable UUID id,
                                  @Valid @RequestBody DepartmentInput body) {
        return new Result<>(service.saveDepartment(user(jwt), id, body));
    }

    @DeleteMapping("/colleges/me/departments/{id}")
    Result<?> remove(JwtAuthenticationToken jwt, @PathVariable UUID id) {
        service.deleteDepartment(user(jwt), id);
        return new Result<>(Map.of());
    }
}
