package com.my1project.my1projecg.Controllers;

import com.my1project.my1projecg.Repository.UserRepository;
import com.my1project.my1projecg.dto.UserRegistrationDTO;
import com.my1project.my1projecg.entity.User;
import com.my1project.my1projecg.service.UserService;
import com.my1project.my1projecg.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    @Test
    void register_returnsSuccessMessageWithId() {
        UserRegistrationDTO dto = new UserRegistrationDTO();
        dto.setUsername("filan");
        dto.setPassword("sekret123");
        dto.setRoleName("USER");

        User saved = new User();
        saved.setId(7L);
        when(userService.registerUser("filan", "sekret123", "USER")).thenReturn(saved);

        ResponseEntity<String> response = authController.register(dto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("7"));
    }

    @Test
    void me_returns200() {
        ResponseEntity<Void> response = authController.me();
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void login_success_returnsTokenCookieAndUsername() {
        User user = new User();
        user.setUsername("filan");
        user.setPassword("hashed");

        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("sekret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken("filan")).thenReturn("token-abc");

        ResponseEntity<?> response = authController.login(
                Map.of("username", "filan", "password", "sekret123"));

        assertEquals(HttpStatus.OK, response.getStatusCode());

        String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertNotNull(cookie);
        assertTrue(cookie.contains("jwt=token-abc"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("Max-Age=86400"));

        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) response.getBody();
        assertNotNull(body);
        assertEquals("Login Success", body.get("message"));
        assertEquals("filan", body.get("username"));
    }

    @Test
    void login_returns401WhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        ResponseEntity<?> response = authController.login(
                Map.of("username", "ghost", "password", "x"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Username ose Password gabim!", response.getBody());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_returns401WhenPasswordWrong() {
        User user = new User();
        user.setUsername("filan");
        user.setPassword("hashed");

        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("gabim", "hashed")).thenReturn(false);

        ResponseEntity<?> response = authController.login(
                Map.of("username", "filan", "password", "gabim"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void logout_clearsJwtCookie() {
        ResponseEntity<?> response = authController.logout(mock(HttpServletRequest.class));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Logout successful", response.getBody());

        String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertNotNull(cookie);
        assertTrue(cookie.contains("jwt="));
        assertTrue(cookie.contains("Max-Age=0"));
    }
}
