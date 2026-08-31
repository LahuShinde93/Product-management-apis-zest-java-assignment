package com.zest.assignment.controllers;

import com.zest.assignment.apis.request.LoginRequest;
import com.zest.assignment.apis.request.SignupRequest;
import com.zest.assignment.apis.request.TokenRefreshRequest;
import com.zest.assignment.apis.response.AuthResponse;
import com.zest.assignment.apis.response.TokenRefreshResponse;
import com.zest.assignment.security.UserDetailsImpl;
import com.zest.assignment.services.AuthService;
import com.zest.assignment.utils.GenericResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication & Authorization", description = "Endpoints for user registration, authentication, JWT refresh token, and logout.")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Operation(summary = "User Login", description = "Authenticates user credentials and returns JWT access token and refresh token.")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        logger.info("Started authenticateUser for user: {}", loginRequest.getUsername());
        AuthResponse response = authService.authenticateUser(loginRequest);
        logger.info("Completed authenticateUser for user: {}", loginRequest.getUsername());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "User Registration (Signup)", description = "Registers a new user account with specified role (e.g. super_admin, customer_admin, user, observer).")
    @PostMapping("/signup")
    public ResponseEntity<GenericResponse> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        logger.info("Started registerUser for user: {}", signUpRequest.getUsername());
        authService.registerUser(signUpRequest);
        logger.info("Completed registerUser for user: {}", signUpRequest.getUsername());
        return ResponseEntity.ok(new GenericResponse("User registered successfully!"));
    }

    @Operation(summary = "Refresh JWT Access Token", description = "Generates a new access token using a valid refresh token.")
    @PostMapping("/refreshtoken")
    public ResponseEntity<TokenRefreshResponse> refreshtoken(@Valid @RequestBody TokenRefreshRequest request) {
        logger.info("Started refreshtoken");
        TokenRefreshResponse response = authService.refreshToken(request);
        logger.info("Completed refreshtoken");
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "User Logout", description = "Logs out the authenticated user and revokes their refresh token.")
    @PostMapping("/logout")
    public ResponseEntity<GenericResponse> logoutUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        logger.info("Started logoutUser for user: {}", username);
        authService.logoutUser(username);
        logger.info("Completed logoutUser for user: {}", username);
        return ResponseEntity.ok(new GenericResponse("Log out successful"));
    }
}
