package com.monlivreur.service;

import com.monlivreur.dto.request.LoginRequest;
import com.monlivreur.dto.request.RegisterRequest;
import com.monlivreur.dto.response.AuthResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.repository.UserRepository;
import com.monlivreur.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerShouldSaveUserAndReturnAuthResponse() {
        RegisterRequest request = new RegisterRequest();
        request.setNom("Doe");
        request.setPrenom("Jane");
        request.setEmail("jane@example.com");
        request.setPassword("secret123");
        request.setTelephone("0600000000");
        request.setRole(Role.CLIENT);

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            return user;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        AuthResponse response = authService.register(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getType()).isEqualTo("Bearer");
        assertThat(response.getUserId()).isEqualTo(10L);
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
        assertThat(response.getRole()).isEqualTo(Role.CLIENT);
        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    void registerShouldThrowWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("duplicate@example.com");

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Un compte existe déjà avec cet email");
    }

    @Test
    void loginShouldAuthenticateAndReturnToken() {
        LoginRequest request = new LoginRequest();
        request.setEmail("client@example.com");
        request.setPassword("secret123");

        User user = User.builder()
                .id(7L)
                .nom("Doe")
                .prenom("John")
                .email(request.getEmail())
                .password("encoded")
                .role(Role.CLIENT)
                .build();

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-login");

        AuthResponse response = authService.login(request);

        assertThat(response.getToken()).isEqualTo("jwt-login");
        assertThat(response.getUserId()).isEqualTo(7L);
        verify(authenticationManager).authenticate(
                new UsernamePasswordAuthenticationToken("client@example.com", "secret123")
        );
    }
}
