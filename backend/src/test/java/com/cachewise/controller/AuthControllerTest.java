package com.cachewise.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.cachewise.entity.UserAccount;
import com.cachewise.repository.UserAccountRepository;
import com.cachewise.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock UserDetailsService userDetailsService;
    @Mock UserAccountRepository accounts;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;

    @InjectMocks AuthController controller;

    @Test
    void registrationCreatesUserWithEncodedPasswordAndReturnsToken() {
        when(accounts.existsByUsernameIgnoreCase("newuser")).thenReturn(false);
        when(accounts.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass1!")).thenReturn("$2a$encoded");
        when(jwtService.generateToken("newuser")).thenReturn("signed.jwt.token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        var result = controller.register(new AuthController.RegisterRequest(
                "New User", "newuser", "NEW@example.com",
                "StrongPass1!", "StrongPass1!"));

        assertEquals("signed.jwt.token", result.token());
        verify(accounts).save(any(UserAccount.class));
        verify(passwordEncoder).encode("StrongPass1!");
    }

    @Test
    void registrationRejectsDuplicateUsername() {
        when(accounts.existsByUsernameIgnoreCase("newuser")).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> controller.register(
                new AuthController.RegisterRequest(
                        "New User", "newuser", "new@example.com",
                        "StrongPass1!", "StrongPass1!")));

        verify(accounts, never()).save(any());
    }

    @Test
    void loginAcceptsConfiguredUserDetailsAndIssuesToken() {
        var user = User.withUsername("cachewise-admin")
                .password("$2a$encoded")
                .roles("USER")
                .build();
        when(userDetailsService.loadUserByUsername("cachewise-admin")).thenReturn(user);
        when(passwordEncoder.matches("Password1!", "$2a$encoded")).thenReturn(true);
        when(jwtService.generateToken("cachewise-admin")).thenReturn("signed.jwt.token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        var result = controller.login(new AuthController.LoginRequest("cachewise-admin", "Password1!"));

        assertEquals("signed.jwt.token", result.token());
    }
}
