package com.zest.assignment.services;

import com.zest.assignment.apis.request.LoginRequest;
import com.zest.assignment.apis.request.SignupRequest;
import com.zest.assignment.apis.request.TokenRefreshRequest;
import com.zest.assignment.apis.response.AuthResponse;
import com.zest.assignment.apis.response.TokenRefreshResponse;
import com.zest.assignment.dao.RefreshTokenRepository;
import com.zest.assignment.dao.UserRepository;
import com.zest.assignment.exceptions.BadRequestException;
import com.zest.assignment.exceptions.TokenRefreshException;
import com.zest.assignment.models.RefreshToken;
import com.zest.assignment.models.User;
import com.zest.assignment.security.JwtTokenProvider;
import com.zest.assignment.security.UserDetailsImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtTokenProvider jwtUtils;

    @InjectMocks
    private AuthService authService;

    private User user;
    private RefreshToken refreshToken;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTokenDurationMs", 604800000L);

        user = User.builder()
                .id(1L)
                .username("SuperAdmin")
                .email("superadmin@example.com")
                .password("encoded_pass")
                .role("super_admin")
                .build();

        refreshToken = new RefreshToken();
        refreshToken.setId(1L);
        refreshToken.setUser(user);
        refreshToken.setToken("mocked-uuid-refresh-token");
        refreshToken.setExpiryDate(Instant.now().plusMillis(604800000L));
    }

    @Test
    @DisplayName("authenticateUser - Success")
    void testAuthenticateUser_Success() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("SuperAdmin");
        loginRequest.setPassword("password123");

        UserDetailsImpl userDetails = UserDetailsImpl.build(user);
        Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(jwtUtils.generateJwtToken(authentication)).thenReturn("mocked-jwt-token");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(refreshToken);

        AuthResponse response = authService.authenticateUser(loginRequest);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("mocked-jwt-token");
        assertThat(response.getUsername()).isEqualTo("SuperAdmin");
        assertThat(response.getRoles()).contains("ROLE_SUPER_ADMIN");
        verify(refreshTokenRepository, times(1)).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("registerUser - Success")
    void testRegisterUser_Success() {
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername("newUser");
        signupRequest.setEmail("newuser@example.com");
        signupRequest.setPassword("pass123");
        signupRequest.setRole("user");

        when(userRepository.existsByUsername("newUser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
        when(encoder.encode("pass123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        authService.registerUser(signupRequest);

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("registerUser - Duplicate Username throws BadRequestException")
    void testRegisterUser_DuplicateUsername() {
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername("SuperAdmin");
        signupRequest.setEmail("admin@example.com");

        when(userRepository.existsByUsername("SuperAdmin")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerUser(signupRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Username is already taken");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("registerUser - Duplicate Email throws BadRequestException")
    void testRegisterUser_DuplicateEmail() {
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername("newUser");
        signupRequest.setEmail("superadmin@example.com");

        when(userRepository.existsByUsername("newUser")).thenReturn(false);
        when(userRepository.existsByEmail("superadmin@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerUser(signupRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Email is already in use");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("refreshToken - Success")
    void testRefreshToken_Success() {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("mocked-uuid-refresh-token");

        when(refreshTokenRepository.findByToken("mocked-uuid-refresh-token")).thenReturn(Optional.of(refreshToken));
        when(jwtUtils.generateTokenFromUsername("SuperAdmin", "ROLE_SUPER_ADMIN")).thenReturn("new-access-token");

        TokenRefreshResponse response = authService.refreshToken(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("mocked-uuid-refresh-token");
    }

    @Test
    @DisplayName("refreshToken - Expired Refresh Token throws TokenRefreshException")
    void testRefreshToken_Expired() {
        refreshToken.setExpiryDate(Instant.now().minusSeconds(3600)); // Expired

        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("expired-token");

        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(refreshToken));

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(TokenRefreshException.class)
                .hasMessageContaining("Refresh token was expired");

        verify(refreshTokenRepository, times(1)).delete(refreshToken);
    }

    @Test
    @DisplayName("logoutUser - Success")
    void testLogoutUser_Success() {
        when(userRepository.findByUsername("SuperAdmin")).thenReturn(Optional.of(user));
        when(refreshTokenRepository.deleteByUser(user)).thenReturn(1);

        authService.logoutUser("SuperAdmin");

        verify(refreshTokenRepository, times(1)).deleteByUser(user);
    }
}
