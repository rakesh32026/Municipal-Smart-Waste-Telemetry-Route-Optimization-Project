package com.ecoclean.auth.controller;

import com.ecoclean.auth.dto.LoginRequest;
import com.ecoclean.auth.dto.RegisterRequest;
import com.ecoclean.auth.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Test
    void testRegister_Success() throws Exception {
        String uniqueUsername = "mvcuser_" + System.currentTimeMillis();
        RegisterRequest req = new RegisterRequest(uniqueUsername, "password123", uniqueUsername + "@ecoclean.org", "DRIVER", "MVC User");

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value(uniqueUsername))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("DRIVER");
    }

    @Test
    void testRegister_ValidationFailure_BlankUsername() throws Exception {
        RegisterRequest req = new RegisterRequest("", "password123", "mvc@ecoclean.org", "DRIVER", "MVC User");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testLogin_Success() throws Exception {
        LoginRequest req = new LoginRequest("admin", "admin123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void testLogin_InvalidCredentials_Returns400() throws Exception {
        LoginRequest req = new LoginRequest("admin", "wrongPassword");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void testValidateToken_InvalidToken_Returns400() throws Exception {
        mockMvc.perform(get("/auth/validate")
                        .param("token", "invalid.jwt.token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void testRegister_InvalidEmail_Returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("bademailuser", "password123", "not-an-email", "DRIVER", "Bad Email");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testRegister_InvalidRole_Returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("badroleuser", "password123", "badrole@ecoclean.org", "SUPERUSER", "Bad Role");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void testRegister_AdminWithoutAdminAuth_Returns403() throws Exception {
        String uniqueUsername = "unauthadmin_" + System.currentTimeMillis();
        RegisterRequest req = new RegisterRequest(uniqueUsername, "password123", uniqueUsername + "@ecoclean.org", "ADMIN", "Unauth Admin");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void testRegister_AdminWithAdminAuth_Returns200() throws Exception {
        String adminToken = jwtService.generateToken("admin", "ADMIN", 1L);
        String uniqueUsername = "authadmin_" + System.currentTimeMillis();
        RegisterRequest req = new RegisterRequest(uniqueUsername, "password123", uniqueUsername + "@ecoclean.org", "ADMIN", "Auth Admin");

        mockMvc.perform(post("/auth/register")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void testGetDrivers_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get("/auth/drivers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void testGetDrivers_Authenticated_Returns200() throws Exception {
        String driverToken = jwtService.generateToken("driver1", "DRIVER", 2L);

        MvcResult result = mockMvc.perform(get("/auth/drivers")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("driver1");
    }
}
