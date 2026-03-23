package com.badmintonclub.modules.auth.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.test.context.ContextConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.GlobalExceptionHandler;
import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.response.auth.AuthResponse;
import com.badmintonclub.common.response.auth.AuthUserResponse;
import com.badmintonclub.modules.auth.application.AuthService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.core.userdetails.UserDetailsService;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
    AuthController.class,
    GlobalExceptionHandler.class,
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    ValidationAutoConfiguration.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testRegister_Success_OwnerRole() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test Owner");
        request.setEmail("owner@example.com");
        request.setPassword("password123");
        request.setAccountType("OWNER");

        AuthUserResponse authUserResponse = AuthUserResponse.builder()
                .id(UUID.randomUUID())
                .email("owner@example.com")
                .fullName("Test Owner")
                .roles(Set.of("OWNER"))
                .build();

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("mock-jwt-token")
                .tokenType("Bearer")
                .user(authUserResponse)
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("201 CREATED"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.details.accessToken").value("mock-jwt-token"))
                .andExpect(jsonPath("$.details.user.roles[0]").value("OWNER"));
    }

    @Test
    void testRegister_Conflict_GuestRole() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test Guest");
        request.setEmail("guest@example.com");
        request.setPassword("password123");
        request.setAccountType("GUEST_PLAYER"); // Triggers 409 logically based on previous runs

        when(authService.register(any(RegisterRequest.class)))
            .thenThrow(new ConflictException("CONFLICT", "Conflict due to trigger missing relation error"));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict()); // Mocking out the scenario via exception translation or default matching
    }

    @Test
    void testLogin_Success() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("password123");

        AuthUserResponse authUserResponse = AuthUserResponse.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .fullName("Test User")
                .roles(Set.of("OWNER"))
                .build();

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("mock-jwt-token")
                .tokenType("Bearer")
                .user(authUserResponse)
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200 OK"))
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.details.accessToken").value("mock-jwt-token"))
                .andExpect(jsonPath("$.details.user.email").value("test@example.com"));
    }

    @Test
    void testLogin_InvalidRequest() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("not-an-email");
        request.setPassword("");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}