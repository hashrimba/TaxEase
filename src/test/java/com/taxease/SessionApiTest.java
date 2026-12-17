package com.taxease;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class SessionApiTest extends ApiTestSupport {
    @Test
    void renewalConsumesOnePairAndLeavesOtherLoginsAlone() throws Exception {
        JsonNode first = register();
        String email = first.get("user").get("email").asText();
        JsonNode second = call(post("/api/auth/login"), null, login(email, password), 200);
        String url = "/api/auth/refresh";
        String access = first.get("accessToken").asText();
        String other = second.get("accessToken").asText();
        call(post(url), null, refreshBody(first), 401);
        call(post(url), other, refreshBody(first), 401);
        JsonNode next = call(post(url), access, refreshBody(first), 200);
        assertThat(next.get("refreshToken")).isNotEqualTo(first.get("refreshToken"));
        call(get("/api/users/me"), access, null, 401);
        String current = next.get("accessToken").asText();
        call(post(url), current, refreshBody(first), 401);
        call(post("/api/auth/logout"), current, null, 204);
        call(post(url), current, refreshBody(next), 401);
        call(post(url), other, refreshBody(second), 200);
    }

    private String refreshBody(JsonNode login) {
        return "{\"refreshToken\":" + login.get("refreshToken") + "}";
    }
}
