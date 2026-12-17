package com.taxease.invoice.dto;

import com.taxease.invoice.entity.InvoiceStatus;
import jakarta.validation.constraints.NotNull;

public record InvoiceStatusRequest(@NotNull(message = "status is required") InvoiceStatus status) {
}
