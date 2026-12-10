package com.campusconnect.controller;

import com.campusconnect.dto.ApiDtos;
import com.campusconnect.model.User;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserRepository userRepository;

    public AuthController(
            AuthService authService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            UserRepository userRepository) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken csrfToken) {
        return csrfToken;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiDtos.UserView> register(@Valid @RequestBody ApiDtos.RegisterRequest request) {
        authService.registerStudent(request.username(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiDtos.UserView(request.username().trim(), User.Role.STUDENT.name()));
    }

    @PostMapping("/login")
    public ApiDtos.UserView login(
            @Valid @RequestBody ApiDtos.LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        final Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Username or password is incorrect.");
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);
        User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated account could not be loaded."));
        if (request.role() != null && !request.role().isBlank()) {
            try {
                User.Role requestedRole = User.Role.valueOf(request.role().trim().toUpperCase());
                if (user.getRole() != requestedRole) {
                    throw new org.springframework.web.server.ResponseStatusException(
                            HttpStatus.UNAUTHORIZED, "The account does not belong to that portal.");
                }
            } catch (IllegalArgumentException exception) {
                throw new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "The selected portal is invalid.");
            }
        }
        return new ApiDtos.UserView(user.getUsername(), user.getRole().name());
    }

    @GetMapping("/me")
    public ResponseEntity<ApiDtos.UserView> currentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            return ResponseEntity.noContent().build();
        }
        User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated account could not be loaded."));
        return ResponseEntity.ok(new ApiDtos.UserView(user.getUsername(), user.getRole().name()));
    }
}
