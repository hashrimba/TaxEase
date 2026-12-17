package com.taxease.invoice.dto;

import com.taxease.common.StateCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record InvoiceRequest(
        @NotBlank(message = "customerName is required") @Size(max = 100) String customerName,
        @NotBlank(message = "customerStateCode is required") @StateCode String customerStateCode,
        @NotNull(message = "invoiceDate is required") LocalDate invoiceDate,
        @NotEmpty(message = "at least one item is required") @Size(max = 100, message = "an invoice may contain at most 100 items") List<@NotNull @Valid InvoiceItemRequest> items) {
}
