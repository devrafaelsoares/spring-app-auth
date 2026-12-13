package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.domain.user.RoleEnum;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.repositories.RoleRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.UserRepository;
import br.devrafaelsoares.SpringBootAuth.security.TokenStore;
import br.devrafaelsoares.SpringBootAuth.services.JwtService;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Segurança: acesso a endpoints protegidos")
class SecurityAccessTest {

    private static final String ME = "/api/v1/users/me";
    private static final String AUDIT = "/api/v1/audit/login-attempts";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TokenStore tokenStore;

    private User createUser(RoleEnum role, boolean enabled) {
        String username = "user_" + UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(User.builder()
                .name("Teste")
                .username(username)
                .email(username + "@test.com")
                .password(passwordEncoder.encode("senha-forte-123"))
                .isEnabled(enabled)
                .roles(Set.of(roleRepository.findByName(role.name()).orElseThrow()))
                .build());
    }

    private Cookie accessCookie(User user) {
        return new Cookie("access_token", jwtService.generateToken(user));
    }

    @Test
    @DisplayName("Sem token responde 401")
    void withoutToken() throws Exception {
        mockMvc.perform(get(ME)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Com token válido responde 200 com o próprio usuário")
    void withValidToken() throws Exception {
        User user = createUser(RoleEnum.USER, true);

        mockMvc.perform(get(ME).cookie(accessCookie(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(user.getUsername()));
    }

    @Test
    @DisplayName("Token com payload adulterado responde 401")
    void tamperedToken() throws Exception {
        User user = createUser(RoleEnum.USER, true);
        User admin = createUser(RoleEnum.SUPER_ADMIN, true);
        String[] userToken = jwtService.generateToken(user).split("\\.");
        String[] adminToken = jwtService.generateToken(admin).split("\\.");
        String forged = userToken[0] + "." + adminToken[1] + "." + userToken[2];

        mockMvc.perform(get(ME).cookie(new Cookie("access_token", forged)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token qualquer, sem assinatura válida, responde 401")
    void garbageToken() throws Exception {
        mockMvc.perform(get(ME).cookie(new Cookie("access_token", "eyJhbGciOiJub25lIn0.eyJzdWIiOiJhZG1pbiJ9.")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token revogado (logout) responde 401")
    void revokedToken() throws Exception {
        User user = createUser(RoleEnum.USER, true);
        when(tokenStore.isRevoked(any(DecodedJWT.class))).thenReturn(true);

        mockMvc.perform(get(ME).cookie(accessCookie(user)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Conta desativada com token ainda válido responde 401")
    void disabledAccount() throws Exception {
        User user = createUser(RoleEnum.USER, false);

        mockMvc.perform(get(ME).cookie(accessCookie(user)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Usuário sem o privilégio de auditoria responde 403")
    void withoutPrivilege() throws Exception {
        User user = createUser(RoleEnum.USER, true);

        mockMvc.perform(get(AUDIT).cookie(accessCookie(user)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Usuário com o privilégio de auditoria responde 200")
    void withPrivilege() throws Exception {
        User support = createUser(RoleEnum.SUPPORT, true);

        mockMvc.perform(get(AUDIT).cookie(accessCookie(support)))
                .andExpect(status().isOk());
    }

}
