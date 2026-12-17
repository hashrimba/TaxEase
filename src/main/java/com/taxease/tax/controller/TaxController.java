package com.taxease.tax.controller;

import com.taxease.tax.dto.TaxRequest;
import com.taxease.tax.dto.TaxResponse;
import com.taxease.tax.service.TaxService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tax")
public class TaxController {
    private final TaxService service;
    public TaxController(TaxService service) { this.service = service; }
    @PostMapping("/calculate") @ResponseStatus(HttpStatus.CREATED)
    public TaxResponse calculate(@AuthenticationPrincipal Long userId, @Valid @RequestBody TaxRequest request) {
        return service.calculate(userId, request);
    }
    @GetMapping("/history")
    public List<TaxResponse> history(@AuthenticationPrincipal Long userId) { return service.history(userId); }
}
