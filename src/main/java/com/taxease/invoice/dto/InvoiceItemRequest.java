package com.taxease.invoice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record InvoiceItemRequest(
        @NotBlank(message = "description is required") @jakarta.validation.constraints.Size(max = 250) String description,
        @Min(value = 1, message = "quantity must be at least 1") @Max(value = 1_000_000, message = "quantity is too large") int quantity,
        @NotNull(message = "unitPrice is required") @DecimalMin(value = "0.01", message = "unitPrice must be above 0") @Digits(integer = 11, fraction = 2) BigDecimal unitPrice,
        @NotNull(message = "gstRate is required") @Digits(integer = 2, fraction = 2) BigDecimal gstRate,
        @DecimalMin(value = "0.00", message = "discountPercent must not be negative") @DecimalMax(value = "100.00", message = "discountPercent must be at most 100") @Digits(integer = 3, fraction = 2) BigDecimal discountPercent) {
}
