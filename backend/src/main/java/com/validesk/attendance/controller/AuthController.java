package com.validesk.attendance.controller;

import com.validesk.attendance.dto.AuthDtos.AuthResponse;
import com.validesk.attendance.dto.AuthDtos.LoginRequest;
import com.validesk.attendance.dto.AuthDtos.RegisterRequest;
import com.validesk.attendance.dto.AuthDtos.SetupResponse;
import com.validesk.attendance.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/setup")
    public SetupResponse setup() {
        return authService.setup();
    }
}
