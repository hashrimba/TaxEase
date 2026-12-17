package com.taxease.tax.service;

import com.taxease.tax.dto.TaxRequest;
import com.taxease.tax.dto.TaxResponse;
import com.taxease.tax.entity.TaxCalculation;
import com.taxease.tax.repository.TaxCalculationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaxService {
    private final TaxCalculator calculator;
    private final TaxCalculationRepository repository;
    private final Clock clock;
    public TaxService(TaxCalculator calculator, TaxCalculationRepository repository, Clock clock) {
        this.calculator = calculator; this.repository = repository; this.clock = clock;
    }
    @Transactional
    public TaxResponse calculate(Long ownerId, TaxRequest request) {
        TaxCalculation saved = repository.save(new TaxCalculation(ownerId, calculator.calculate(request), Instant.now(clock)));
        return TaxResponse.from(saved);
    }
    @Transactional(readOnly = true)
    public List<TaxResponse> history(Long ownerId) {
        return repository.findByOwnerIdOrderByCalculatedAtDesc(ownerId).stream().map(TaxResponse::from).toList();
    }
}
