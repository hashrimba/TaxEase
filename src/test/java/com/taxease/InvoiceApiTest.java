package com.taxease;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class InvoiceApiTest extends ApiTestSupport {
    private static final String URL = "/api/invoices";
    private static final String INVOICE = """
            {"customerName":"Nila Stores","customerStateCode":"MH","invoiceDate":"2026-04-01",
             "items":[{"description":"Laptop","quantity":2,"unitPrice":50000,"gstRate":18,"discountPercent":10},
                      {"description":"Mouse","quantity":5,"unitPrice":499,"gstRate":5}]}
            """;

    @Test
    void draftEditsRecalculateGstAndOnlyIssuedOrPaidSalesCount() throws Exception {
        String owner = token();
        JsonNode created = call(post(URL), owner, INVOICE, 201);
        String path = URL + "/" + created.get("id");
        assertThat(created.get("status").asText()).isEqualTo("DRAFT");
        assertThat(created.get("totalCgst").decimalValue()).isEqualByComparingTo("8162.38");
        assertThat(created.get("totalSgst").decimalValue()).isEqualByComparingTo("8162.37");
        assertThat(created.get("grandTotal").decimalValue()).isEqualByComparingTo("108820");
        assertThat(call(get(path), owner, null, 200)).isEqualTo(created);
        assertThat(summary(owner).get("invoiceCount").asInt()).isZero();
        JsonNode changed = call(put(path), owner, INVOICE.replace("MH", "KA"), 200);
        assertThat(changed.get("totalIgst").decimalValue()).isEqualByComparingTo("16324.75");
        assertThat(changed.get("items").size()).isEqualTo(2);
        assertThat(call(get(path), owner, null, 200)).isEqualTo(changed);
        changeStatus(owner, path, "PAID", 409);
        changeStatus(owner, path, "ISSUED", 200);
        call(put(path), owner, INVOICE, 409);
        call(delete(path), owner, null, 409);
        assertThat(summary(owner).get("totalSales").decimalValue()).isEqualByComparingTo("92495");
        changeStatus(owner, path, "PAID", 200);
        changeStatus(owner, path, "CANCELLED", 409);
        assertThat(summary(owner).get("totalIgst").decimalValue()).isEqualByComparingTo("16324.75");
        String another = URL + "/" + call(post(URL), owner, INVOICE, 201).get("id");
        changeStatus(owner, another, "ISSUED", 200);
        changeStatus(owner, another, "CANCELLED", 200);
        assertThat(summary(owner).get("invoiceCount").asInt()).isOne();
        JsonNode page = call(get(URL + "?size=1&status=PAID&from=2026-04-01&to=2026-04-01"), owner, null, 200);
        assertThat(page.get("page").get("totalElements").asInt()).isOne();
        assertThat(page.get("content").get(0).get("id")).isEqualTo(created.get("id"));
    }

    @Test
    void otherOwnersCannotDiscoverAnInvoiceByAnyOperation() throws Exception {
        String owner = token();
        String other = token();
        String path = URL + "/" + call(post(URL), owner, INVOICE, 201).get("id");
        call(get(path), other, null, 404);
        call(put(path), other, INVOICE, 404);
        call(delete(path), other, null, 404);
        changeStatus(other, path, "ISSUED", 404);
        assertThat(call(get(URL), other, null, 200).get("content").size()).isZero();
        changeStatus(owner, path, "ISSUED", 200);
        assertThat(summary(other).get("invoiceCount").asInt()).isZero();
    }

    @Test
    void financialYearsAreIndependentAndDeletedNumbersStayUsed() throws Exception {
        String owner = token();
        String march = INVOICE.replace("2026-04-01", "2026-03-31");
        JsonNode previous = call(post(URL), owner, march, 201);
        assertThat(previous.get("invoiceNumber").asText()).isEqualTo("INV-2025-26-0001");
        JsonNode april = call(post(URL), owner, INVOICE, 201);
        assertThat(april.get("invoiceNumber").asText()).isEqualTo("INV-2026-27-0001");
        String path = URL + "/" + april.get("id");
        call(put(path), owner, march, 409);
        call(delete(path), owner, null, 204);
        call(get(path), owner, null, 404);
        assertThat(call(post(URL), owner, INVOICE, 201).get("invoiceNumber").asText()).isEqualTo("INV-2026-27-0002");
    }

    @Test
    void concurrentFirstRequestsAllocateDistinctNumbers() throws Exception {
        String owner = token();
        var pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                results.add(pool.submit(() -> call(post(URL), owner, INVOICE, 201).get("invoiceNumber").asText()));
            }
            List<String> actual = new ArrayList<>();
            for (Future<String> result : results) {
                actual.add(result.get(20, TimeUnit.SECONDS));
            }
            assertThat(actual).containsExactlyInAnyOrder("INV-2026-27-0001", "INV-2026-27-0002",
                    "INV-2026-27-0003", "INV-2026-27-0004");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void invalidInvoicesAndQueriesReturnUsefulErrors() throws Exception {
        String owner = token();
        String tomorrow = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1).toString();
        call(post(URL), owner, INVOICE.replace("2026-04-01", tomorrow), 400);
        call(post(URL), owner, INVOICE.replace("18", "7"), 400);
        call(post(URL), owner, INVOICE.replace("MH", "XX"), 400);
        call(post(URL), owner, INVOICE.replace("499", "0"), 400);
        call(post(URL), owner, INVOICE.replace("quantity\":2", "quantity\":1.5"), 400);
        call(post(URL), owner, INVOICE.replace("[{", "[null,{"), 400);
        call(get(URL + "?size=101"), owner, null, 400);
        call(get(URL + "?from=2026-03-31&to=2026-01-01"), owner, null, 400);
        call(get(URL + "/summary?month=2026-13"), owner, null, 400);
    }

    private JsonNode summary(String owner) throws Exception {
        return call(get(URL + "/summary?month=2026-04"), owner, null, 200);
    }

    private void changeStatus(String owner, String path, String status, int expected) throws Exception {
        call(patch(path + "/status"), owner, "{\"status\":\"" + status + "\"}", expected);
    }
}
