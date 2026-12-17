package com.taxease.invoice.controller;

import com.taxease.invoice.dto.InvoiceRequest;
import com.taxease.invoice.dto.InvoiceResponse;
import com.taxease.invoice.dto.InvoiceStatusRequest;
import com.taxease.invoice.dto.MonthlySummaryResponse;
import com.taxease.invoice.entity.InvoiceStatus;
import com.taxease.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {
    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> create(@AuthenticationPrincipal Long userId,
            @Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.create(userId, request));
    }

    @GetMapping
    public Page<InvoiceResponse> list(@AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return invoiceService.list(userId, page, size, status, from, to);
    }

    @GetMapping("/{invoiceId}")
    public InvoiceResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long invoiceId) {
        return invoiceService.get(userId, invoiceId);
    }

    @PutMapping("/{invoiceId}")
    public InvoiceResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long invoiceId,
            @Valid @RequestBody InvoiceRequest request) {
        return invoiceService.update(userId, invoiceId, request);
    }

    @DeleteMapping("/{invoiceId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long invoiceId) {
        invoiceService.delete(userId, invoiceId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{invoiceId}/status")
    public InvoiceResponse changeStatus(@AuthenticationPrincipal Long userId, @PathVariable Long invoiceId,
            @Valid @RequestBody InvoiceStatusRequest request) {
        return invoiceService.changeStatus(userId, invoiceId, request.status());
    }

    @GetMapping("/summary")
    public MonthlySummaryResponse summary(@AuthenticationPrincipal Long userId, @RequestParam String month) {
        return invoiceService.summary(userId, month);
    }
}
