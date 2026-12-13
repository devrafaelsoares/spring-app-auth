package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.repositories.UserConfirmationRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Fluxo completo com Postgres e Redis reais")
class AuthFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    private static final String CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserConfirmationRepository confirmationRepository;

    private static MockHttpServletRequestBuilder asBrowser(MockHttpServletRequestBuilder request) {
        return request
                .header("User-Agent", CHROME_UA)
                .header("Accept-Language", "pt-BR")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-CH-UA", "\"Chromium\";v=\"120\"");
    }

    private static Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertNotNull(cookie, "cookie " + name + " ausente");
        return cookie;
    }

    @Test
    @DisplayName("Cadastro, confirmação, login, refresh com rotação e logout revogando a sessão")
    void fullFlow() throws Exception {
        String username = "flow_" + UUID.randomUUID().toString().substring(0, 8);
        String password = "senha-forte-123";

        mockMvc.perform(asBrowser(post("/api/v1/auth/register"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Fluxo","username":"%s","email":"%s@test.com","password":"%s"}
                                """.formatted(username, username, password)))
                .andExpect(status().isCreated());

        mockMvc.perform(asBrowser(post("/api/v1/auth/login"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isForbidden());

        UUID token = confirmationRepository.findByUser(userRepository.findByUsername(username).orElseThrow())
                .orElseThrow().getToken();
        mockMvc.perform(get("/api/v1/auth/confirm").param("token", token.toString()))
                .andExpect(status().isOk());

        MvcResult login = mockMvc.perform(asBrowser(post("/api/v1/auth/login"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        Cookie access = cookie(login, "access_token");
        Cookie refresh = cookie(login, "refresh_token");
        cookie(login, "device_id");

        mockMvc.perform(get("/api/v1/users/me").cookie(access)).andExpect(status().isOk());

        MvcResult refreshed = mockMvc.perform(post("/api/v1/auth/refresh").cookie(refresh))
                .andExpect(status().isOk())
                .andReturn();
        Cookie newAccess = cookie(refreshed, "access_token");
        Cookie newRefresh = cookie(refreshed, "refresh_token");

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/logout").cookie(newAccess, newRefresh)).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me").cookie(newAccess)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(newRefresh)).andExpect(status().isUnauthorized());
    }

}
