package com.taxease.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.taxease.common.ApiException;
import com.taxease.invoice.dto.InvoiceItemRequest;
import com.taxease.invoice.service.InvoiceCalculator;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class InvoiceCalculatorTest {
    private final InvoiceCalculator calculator = new InvoiceCalculator();

    @Test
    void calculatesTheRequiredIntraStateInvoiceWithHalfUpGstSplit() {
        InvoiceCalculator.Calculation result = calculator.calculate("MH", "MH", List.of(
                item("Laptop", 2, "50000", "18", "10"), item("Mouse", 5, "499", "5", null)));

        assertThat(result.subTotal()).isEqualByComparingTo("92495.00");
        assertThat(result.totalCgst()).isEqualByComparingTo("8162.38");
        assertThat(result.totalSgst()).isEqualByComparingTo("8162.37");
        assertThat(result.totalIgst()).isEqualByComparingTo("0.00");
        assertThat(result.grandTotal()).isEqualByComparingTo("108820.00");
        assertThat(result.roundOff()).isEqualByComparingTo("0.25");
        assertThat(result.items()).extracting(InvoiceCalculator.CalculatedItem::sortOrder).containsExactly(1, 2);
    }

    @Test
    void calculatesTheRequiredInterStateInvoice() {
        InvoiceCalculator.Calculation result = calculator.calculate("MH", "KA", List.of(
                item("Laptop", 2, "50000", "18", "10"), item("Mouse", 5, "499", "5", null)));

        assertThat(result.totalCgst()).isEqualByComparingTo("0.00");
        assertThat(result.totalSgst()).isEqualByComparingTo("0.00");
        assertThat(result.totalIgst()).isEqualByComparingTo("16324.75");
        assertThat(result.grandTotal()).isEqualByComparingTo("108820.00");
    }

    @Test
    void rejectsAnUnspecifiedGstRate() {
        assertThatThrownBy(() -> calculator.calculate("MH", "MH", List.of(item("Book", 1, "100", "7", "0"))))
                .isInstanceOf(ApiException.class);
    }

    private InvoiceItemRequest item(String description, int quantity, String unitPrice, String gstRate,
            String discountPercent) {
        return new InvoiceItemRequest(description, quantity, new BigDecimal(unitPrice), new BigDecimal(gstRate),
                discountPercent == null ? null : new BigDecimal(discountPercent));
    }
}
