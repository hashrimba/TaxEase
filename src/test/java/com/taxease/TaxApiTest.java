package com.taxease;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class TaxApiTest extends ApiTestSupport {
    private static final String CALCULATE = "/api/tax/calculate";
    private static final String HISTORY = "/api/tax/history";
    private static final String SALARY = """
            {"grossSalary":1800000,"otherIncome":50000,"financialYear":"2026-27"}
            """;

    @Test
    void historyIsPrivateOrderedAndIncludesEverySlab() throws Exception {
        String owner = token();
        JsonNode saved = call(post(CALCULATE), owner, SALARY, 201);
        assertThat(saved.get("totalTax").decimalValue()).isEqualByComparingTo("161200");
        assertThat(saved.get("slabs").size()).isEqualTo(7);
        JsonNode next = call(post(CALCULATE), owner, SALARY.replace("1800000", "1200000"), 201);
        assertThat(next.get("rebate").decimalValue()).isEqualByComparingTo("57500");
        assertThat(next.get("totalTax").decimalValue()).isZero();
        JsonNode history = call(get(HISTORY), owner, null, 200);
        assertThat(history.size()).isEqualTo(2);
        assertThat(history.get(0).get("id")).isEqualTo(next.get("id"));
        assertThat(history.get(1).get("slabs")).isEqualTo(saved.get("slabs"));
        assertThat(call(get(HISTORY), token(), null, 200).size()).isZero();
    }

    @Test
    void invalidInputsAreRejectedBeforeSaving() throws Exception {
        String owner = token();
        call(post(CALCULATE), owner, SALARY.replace("1800000", "-1"), 400);
        call(post(CALCULATE), owner, SALARY.replace("2026-27", "2026-29"), 400);
        call(post(CALCULATE), owner, SALARY.replace("50000", "0.009"), 400);
        call(post(CALCULATE), owner, "{}", 400);
        assertThat(call(get(HISTORY), owner, null, 200).size()).isZero();
    }
}
