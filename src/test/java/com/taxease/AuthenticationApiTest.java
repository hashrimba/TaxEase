package com.taxease;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class AuthenticationApiTest extends ApiTestSupport {
    @Autowired JdbcTemplate database;
    @Autowired PasswordEncoder encoder;

    @Test
    void signupProtectsCredentialsAndRejectsDuplicateEmail() throws Exception {
        String email = newEmail();
        call(post("/api/auth/signup"), null, signup(email).replace(password, "lettersOnly"), 400);
        call(post("/api/auth/signup"), null, signup(email).replace("MH", "ZZ"), 400);
        JsonNode user = call(post("/api/auth/signup"), null, signup(email), 201);
        assertThat(user.toString()).doesNotContain("password", password);
        String hash = database.queryForObject("select password_hash from app_users where email = ?", String.class, email);
        assertThat(encoder.matches(password, hash)).isTrue();
        call(post("/api/auth/signup"), null, signup(email.toUpperCase(java.util.Locale.ROOT)), 409);
    }

    @Test
    void fifthConsecutiveFailureLocksEvenCorrectCredentials() throws Exception {
        String email = newEmail();
        call(post("/api/auth/signup"), null, signup(email), 201);
        String url = "/api/auth/login";
        JsonNode unknown = call(post(url), null, login(newEmail(), password), 401);
        assertThat(unknown.get("message").asText()).isEqualTo("Invalid email or password");
        call(post(url), null, login(email, "wrong"), 401);
        call(post(url), null, login(email, password), 200);
        for (int i = 0; i < 5; i++) {
            assertThat(call(post(url), null, login(email, "wrong"), 401).get("message")).isEqualTo(unknown.get("message"));
        }
        call(post(url), null, login(email, password), 423);
    }

    @Test
    void logoutRevokesOnlyThePresentedToken() throws Exception {
        JsonNode session = register();
        String access = session.get("accessToken").asText();
        String email = session.get("user").get("email").asText();
        String other = call(post("/api/auth/login"), null, login(email, password), 200).get("accessToken").asText();
        assertThat(session.get("expiresInSeconds").asInt()).isEqualTo(1800);
        call(get("/api/users/me"), null, null, 401);
        call(get("/api/users/me"), "broken", null, 401);
        JsonNode me = call(get("/api/users/me"), access, null, 200);
        assertThat(me).isEqualTo(session.get("user"));
        assertThat(me.toString()).doesNotContain("password");
        call(post("/api/auth/logout"), access, null, 204);
        call(get("/api/users/me"), access, null, 401);
        call(get("/api/users/me"), other, null, 200);
    }
}
