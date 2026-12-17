package com.taxease;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    final String password = "Test!9" + UUID.randomUUID();

    String newEmail() {
        return UUID.randomUUID() + "@example.test";
    }

    String signup(String email) {
        return """
                {"fullName":"Asha Rao","email":"%s","password":"%s","stateCode":"MH"}
                """.formatted(email, password);
    }

    String login(String email, String value) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, value);
    }

    JsonNode register() throws Exception {
        String email = newEmail();
        call(post("/api/auth/signup"), null, signup(email), 201);
        return call(post("/api/auth/login"), null, login(email, password), 200);
    }

    String token() throws Exception {
        return register().get("accessToken").asText();
    }

    JsonNode call(MockHttpServletRequestBuilder request, String token, String body, int expected) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        byte[] bytes = mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsByteArray();
        if (expected == 204) {
            assertThat(bytes).isEmpty();
            return null;
        }
        JsonNode result = json.readTree(bytes);
        if (expected >= 400) {
            assertThat(result.hasNonNull("timestamp")).isTrue();
            assertThat(result.path("status").asInt()).isEqualTo(expected);
            assertThat(result.path("error").asText()).isNotBlank();
            assertThat(result.path("message").asText()).isNotBlank();
            assertThat(result.path("path").asText()).startsWith("/api/");
            assertThat(result.toString()).doesNotContain(password);
        }
        return result;
    }
}
