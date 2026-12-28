package com.jobportal.service;

import com.jobportal.dto.AuthResponse;
import com.jobportal.dto.LoginRequest;
import com.jobportal.dto.RegisterRequest;
import com.jobportal.entity.Role;
import com.jobportal.entity.User;
import com.jobportal.repository.UserRepository;
import com.jobportal.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;
    @InjectMocks AuthService authService;

    private RegisterRequest registerRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setName(" Asha ");
        r.setEmail(" C@X.com ");
        r.setPassword("password123");
        r.setRole(Role.CANDIDATE);
        return r;
    }

    private LoginRequest loginRequest() {
        LoginRequest r = new LoginRequest();
        r.setEmail("C@X.com");
        r.setPassword("password123");
        return r;
    }

    @Test
    void registerNormalizesEmailAndHashesPassword() {
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtService.generateToken("c@x.com", "CANDIDATE")).thenReturn("token");

        AuthResponse response = authService.register(registerRequest());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("c@x.com", saved.getValue().getEmail());
        assertEquals("Asha", saved.getValue().getName());
        assertEquals("hashed", saved.getValue().getPassword());
        assertEquals("token", response.token());
    }

    @Test
    void duplicateEmailIsConflict() {
        when(userRepository.existsByEmail("c@x.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(registerRequest()));

        assertEquals(409, ex.getStatusCode().value());
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsToken() {
        User user = User.builder().email("c@x.com").role(Role.CANDIDATE).build();
        when(userRepository.findByEmail("c@x.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("c@x.com", "CANDIDATE")).thenReturn("token");

        assertEquals("token", authService.login(loginRequest()).token());
    }

    @Test
    void wrongPasswordIsUnauthorized() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("bad"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(loginRequest()));

        assertEquals(401, ex.getStatusCode().value());
        verify(jwtService, never()).generateToken(any(), any());
    }
}
