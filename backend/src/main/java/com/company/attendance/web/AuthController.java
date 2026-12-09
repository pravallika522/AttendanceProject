package com.company.attendance.web;

import com.company.attendance.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    record LoginRequest(@NotBlank String email, @NotBlank String password, String code) {}
    record EnrollRequest(@NotBlank String enrollmentToken, @NotBlank String code, @NotBlank String newPassword) {}

    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    AuthService.LoginResult login(@Valid @RequestBody LoginRequest r) {
        return auth.login(r.email(), r.password(), r.code());
    }

    @PostMapping("/enroll")
    AuthService.LoginResult enroll(@Valid @RequestBody EnrollRequest r) {
        return auth.enroll(r.enrollmentToken(), r.code(), r.newPassword());
    }
}
