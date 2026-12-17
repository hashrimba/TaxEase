package com.taxease.invoice.dto;

import java.math.BigDecimal;

public record InvoiceItemResponse(Long id, int sortOrder, String description, int quantity,
        BigDecimal unitPrice, BigDecimal gstRate, BigDecimal discountPercent, BigDecimal lineAmount,
        BigDecimal discountAmount, BigDecimal taxableValue, BigDecimal gstAmount,
        BigDecimal cgst, BigDecimal sgst, BigDecimal igst) {
}
