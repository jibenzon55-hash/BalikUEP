package com.balikuep;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.balikuep.config.JwtConfig;
import com.balikuep.user.Role;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    UserRepository users;
    @Autowired
    JwtEncoder encoder;
    @Autowired
    JwtDecoder decoder;

    @BeforeEach
    void removeUsers() {
        users.deleteAll(users.findAll().stream().filter(user -> user.getRole() == Role.USER).toList());
    }

    @Test
    void registerHashesThePasswordAndSignsIn() throws Exception {
        String token = token(register(Map.of()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("ana@example.com"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist()));

        User saved = users.findByEmail("ana@example.com").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2").doesNotContain("secret-123");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ana Cruz"));
    }

    @Test
    void registerAlwaysCreatesANormalUser() throws Exception {
        register(Map.of("role", "ADMIN")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void registerRejectsBadInput() throws Exception {
        register(Map.of("fullName", " ", "email", "ana", "contactNumber", "abc", "password", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.fullName").exists())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.contactNumber").exists())
                .andExpect(jsonPath("$.fields.password").value("Use at least 8 characters."));
        register(Map.of("password", "ñ".repeat(40))).andExpect(status().isBadRequest());
    }

    @Test
    void oneEmailCanRegisterOnlyOnce() throws Exception {
        register(Map.of()).andExpect(status().isCreated());
        register(Map.of("email", " ANA@Example.com ")).andExpect(status().isConflict());
    }

    @Test
    void loginReturnsATokenThatLasts24Hours() throws Exception {
        register(Map.of());
        Jwt token = decoder.decode(token(login("Ana@example.com", "secret-123").andExpect(status().isOk())));
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(Duration.ofHours(24));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameError() throws Exception {
        register(Map.of());
        String message = "The email or password is incorrect.";
        login("ana@example.com", "wrong-password").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(message));
        login("nobody@example.com", "secret-123").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void missingFakeAndExpiredTokensAreRejected() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Log in")));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer fake.token.here"))
                .andExpect(status().isUnauthorized());

        Instant yesterday = Instant.now().minus(Duration.ofHours(25));
        String expired = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(JwtConfig.ISSUER).subject("1").claim("role", "USER")
                        .issuedAt(yesterday).expiresAt(yesterday.plus(Duration.ofHours(24))).build())).getTokenValue();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdministratorsReachAdminPages() throws Exception {
        String user = token(register(Map.of()));
        String admin = token(login("admin@example.com", "admin-password").andExpect(status().isOk()));

        mvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + user))
                .andExpect(status().isForbidden());
        // Not built yet, so an administrator gets past security and finds nothing
        mvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void guestsCanListCategories() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9));
    }

    private ResultActions register(Map<String, String> changes) throws Exception {
        Map<String, String> body = new HashMap<>(Map.of(
                "fullName", "Ana Cruz", "email", "ana@example.com",
                "contactNumber", "0917 123 4567", "password", "secret-123"));
        body.putAll(changes);
        return send("/api/auth/register", body);
    }

    private ResultActions login(String email, String password) throws Exception {
        return send("/api/auth/login", Map.of("email", email, "password", password));
    }

    private ResultActions send(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private String token(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("token").asText();
    }
}
