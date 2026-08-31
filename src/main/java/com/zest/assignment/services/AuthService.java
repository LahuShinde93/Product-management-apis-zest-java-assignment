package com.zest.assignment.services;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zest.assignment.apis.request.LoginRequest;
import com.zest.assignment.apis.request.SignupRequest;
import com.zest.assignment.apis.request.TokenRefreshRequest;
import com.zest.assignment.apis.response.AuthResponse;
import com.zest.assignment.apis.response.TokenRefreshResponse;
import com.zest.assignment.dao.RefreshTokenRepository;
import com.zest.assignment.dao.UserRepository;
import com.zest.assignment.exceptions.BadRequestException;
import com.zest.assignment.exceptions.ResourceNotFoundException;
import com.zest.assignment.exceptions.TokenRefreshException;
import com.zest.assignment.models.RefreshToken;
import com.zest.assignment.models.User;
import com.zest.assignment.security.JwtTokenProvider;
import com.zest.assignment.security.UserDetailsImpl;
import com.zest.assignment.utils.AppConstants;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private JwtTokenProvider jwtUtils;

    @Value("${app.jwt.refreshExpirationMs}")
    private Long refreshTokenDurationMs;

    @Transactional
    public AuthResponse authenticateUser(LoginRequest loginRequest) {
        logger.info("Authenticating user: {}", loginRequest.getUsername());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        RefreshToken refreshToken = createRefreshToken(userDetails.getId());
        
        logger.info("Successfully authenticated user: {}", loginRequest.getUsername());

        return AuthResponse.builder()
                .token(jwt)
                .refreshToken(refreshToken.getToken())
                .id(userDetails.getId())
                .username(userDetails.getUsername())
                .email(userDetails.getEmail())
                .roles(roles)
                .type("Bearer")
                .build();
    }

    @Transactional
    public void registerUser(SignupRequest signUpRequest) {
        logger.info("Registering new user with username: {}", signUpRequest.getUsername());
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            logger.warn("Registration failed: Username {} is already taken", signUpRequest.getUsername());
            throw new BadRequestException("Error: Username is already taken!");
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            logger.warn("Registration failed: Email {} is already in use", signUpRequest.getEmail());
            throw new BadRequestException("Error: Email is already in use!");
        }

        // Create new user's account
        String roleToAssign = (signUpRequest.getRole() != null && !signUpRequest.getRole().isBlank()) 
                ? signUpRequest.getRole().toLowerCase() 
                : AppConstants.USER;

        User user = User.builder()
                .username(signUpRequest.getUsername())
                .email(signUpRequest.getEmail())
                .password(encoder.encode(signUpRequest.getPassword()))
                .role(roleToAssign)
                .build();

        userRepository.save(user);
        logger.info("User registered successfully: {}", signUpRequest.getUsername());
    }

    @Transactional
    public TokenRefreshResponse refreshToken(TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();
        logger.info("Processing token refresh request");

        return findByToken(requestRefreshToken)
                .map(this::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    // Generate a new JWT that contains the user's role claim with proper prefix
                    String roleClaim = "ROLE_" + (user.getRole() != null ? user.getRole().toUpperCase() : "");
                    String token = jwtUtils.generateTokenFromUsername(user.getUsername(), roleClaim);
                    logger.info("Successfully refreshed token for user: {}", user.getUsername());
                    return TokenRefreshResponse.builder()
                            .accessToken(token)
                            .refreshToken(requestRefreshToken)
                            .tokenType("Bearer")
                            .build();
                })
                .orElseThrow(() -> {
                    logger.error("Token refresh failed: Refresh token is not in database");
                    return new TokenRefreshException(requestRefreshToken, "Refresh token is not in database!");
                });
    }

    @Transactional
    public void logoutUser(String username) {
        logger.info("Logging out user: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
        refreshTokenRepository.deleteByUser(user);
    }

    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    public RefreshToken createRefreshToken(Long userId) {
        RefreshToken refreshToken = new RefreshToken();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    logger.error("Create refresh token failed: User not found with id: {}", userId);
                    return new ResourceNotFoundException("User not found with id: " + userId);
                });
        
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setToken(UUID.randomUUID().toString());

        // Replace existing token if any
        refreshTokenRepository.deleteByUser(user);
        refreshTokenRepository.flush();
        
        return refreshTokenRepository.save(refreshToken);
    }

    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshTokenRepository.delete(token);
            logger.error("Token verification failed: Refresh token expired");
            throw new TokenRefreshException(token.getToken(), "Refresh token was expired. Please make a new signin request");
        }
        return token;
    }

    @Transactional
    public int deleteByUserId(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return refreshTokenRepository.deleteByUser(user);
    }
}
