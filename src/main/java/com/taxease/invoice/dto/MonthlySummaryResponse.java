package com.taxease.invoice.dto;

import java.math.BigDecimal;

public record MonthlySummaryResponse(String month, long invoiceCount, BigDecimal totalSales,
        BigDecimal totalCgst, BigDecimal totalSgst, BigDecimal totalIgst) {
}
