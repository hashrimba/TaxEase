package com.taxease;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class ApiDocsTest extends ApiTestSupport {
    @Test
    void theContractIsProtectedAndDescribesPublicAndPrivateOperations() throws Exception {
        call(get("/v3/api-docs"), null, null, 200);
        var spec = call(get("/v3/api-docs"), token(), null, 200);
        assertThat(spec.at("/components/securitySchemes/bearer/scheme").asText()).isEqualTo("bearer");
        var paths = spec.get("paths");
        assertThat(paths.get("/api/auth/signup").get("post").path("security").isEmpty()).isTrue();
        assertThat(paths.get("/api/invoices").has("post")).isTrue();
        assertThat(paths.get("/api/tax/history").has("get")).isTrue();
    }
}
