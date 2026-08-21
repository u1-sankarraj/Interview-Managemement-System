package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.auth.AuthResponse;
import com.yuvan.interviewscheduler.dto.auth.LoginRequest;
import com.yuvan.interviewscheduler.dto.auth.RegisterRequest;
import com.yuvan.interviewscheduler.entity.User;
import com.yuvan.interviewscheduler.enums.Role;
import com.yuvan.interviewscheduler.exception.EmailAlreadyExistsException;
import com.yuvan.interviewscheduler.exception.InvalidTokenException;
import com.yuvan.interviewscheduler.repository.UserRepository;
import com.yuvan.interviewscheduler.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_createsUser_andReturnsTokens_whenEmailIsNew() {
        RegisterRequest request = new RegisterRequest("Priya HR", "priya@company.com", "SecurePass123", Role.HR);

        when(userRepository.existsByEmail("priya@company.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass123")).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateAccessToken("priya@company.com", "HR", 1L)).thenReturn("access.token");
        when(jwtService.generateRefreshToken("priya@company.com")).thenReturn("refresh.token");

        AuthResponse response = authService.register(request);

        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getAccessToken()).isEqualTo("access.token");
        assertThat(response.getRole()).isEqualTo("HR");
        verify(passwordEncoder).encode("SecurePass123");
    }

    @Test
    void register_throwsEmailAlreadyExists_whenDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("Priya HR", "priya@company.com", "SecurePass123", Role.HR);

        when(userRepository.existsByEmail("priya@company.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_returnsTokens_whenCredentialsAreValid() {
        LoginRequest request = new LoginRequest("priya@company.com", "SecurePass123");
        User user = User.builder().id(1L).fullName("Priya HR").email("priya@company.com")
                .passwordHash("hashed").role(Role.HR).build();

        when(userRepository.findByEmail("priya@company.com")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken("priya@company.com", "HR", 1L)).thenReturn("access.token");
        when(jwtService.generateRefreshToken("priya@company.com")).thenReturn("refresh.token");

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("access.token");
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void login_propagatesBadCredentialsException_onWrongPassword() {
        LoginRequest request = new LoginRequest("priya@company.com", "wrongPassword");

        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager).authenticate(any());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_throwsInvalidToken_whenTokenIsNotRefreshType() {
        when(jwtService.isRefreshToken("access.token.not.refresh")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh("access.token.not.refresh"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("not a valid refresh token");
    }
}
