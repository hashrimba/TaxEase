package com.taxease.invoice.dto;

import com.taxease.invoice.entity.InvoiceStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceResponse(Long id, String invoiceNumber, String customerName, String sellerStateCode,
        String customerStateCode, LocalDate invoiceDate, InvoiceStatus status, List<InvoiceItemResponse> items,
        BigDecimal subTotal, BigDecimal totalCgst, BigDecimal totalSgst, BigDecimal totalIgst,
        BigDecimal grandTotal, BigDecimal roundOff) {
}
