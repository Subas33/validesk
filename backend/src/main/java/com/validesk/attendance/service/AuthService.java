package com.validesk.attendance.service;

import com.validesk.attendance.config.AppProperties;
import com.validesk.attendance.dto.AuthDtos.AuthResponse;
import com.validesk.attendance.dto.AuthDtos.LoginRequest;
import com.validesk.attendance.dto.AuthDtos.RegisterRequest;
import com.validesk.attendance.dto.AuthDtos.SetupResponse;
import com.validesk.attendance.dto.UserDto;
import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppProperties properties;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService, AppProperties properties) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        AppUser manager = null;
        if (request.role() == Role.MANAGER) {
            if (users.countByRole(Role.MANAGER) > 0) {
                if (!properties.getManagerSignupCode().equals(request.managerSignupCode())) {
                    throw ApiException.forbidden("Invalid manager signup code");
                }
            }
        } else if (request.managerId() != null) {
            manager = users.findById(request.managerId()).orElseThrow(() -> ApiException.notFound("Manager not found"));
            if (manager.getRole() != Role.MANAGER) {
                throw ApiException.badRequest("Selected user is not a manager");
            }
        }
        AppUser user = new AppUser();
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setManager(manager);
        user.setEmployeeCode(blankToNull(request.employeeCode()));
        users.save(user);
        return new AuthResponse(jwtService.createToken(user), UserDto.from(user));
    }

    public SetupResponse setup() {
        boolean hasManagers = users.countByRole(Role.MANAGER) > 0;
        return new SetupResponse(hasManagers, hasManagers);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        AppUser user = users.findByEmailIgnoreCase(request.email()).orElseThrow(() -> ApiException.notFound("User not found"));
        return new AuthResponse(jwtService.createToken(user), UserDto.from(user));
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
