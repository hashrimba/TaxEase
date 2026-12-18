package com.taxease.tax.service;

import com.taxease.common.ApiException;
import com.taxease.tax.dto.TaxRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Computes annual income tax using the fixed 7-slab progressive schedule,
 * 75,000 standard deduction, full rebate up to 12,00,000 taxable income, and 4% cess.
 */
@Component
public class TaxCalculator {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal STANDARD_DEDUCTION = new BigDecimal("75000.00");
    private static final BigDecimal REBATE_LIMIT = new BigDecimal("1200000.00");
    private static final BigDecimal CESS_RATE = new BigDecimal("4");
    private static final BigDecimal MONTHS_IN_YEAR = new BigDecimal("12");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private static final List<TaxSlab> SLABS = List.of(
            new TaxSlab(new BigDecimal("0.00"), new BigDecimal("400000.00"), new BigDecimal("0.00")),
            new TaxSlab(new BigDecimal("400000.00"), new BigDecimal("800000.00"), new BigDecimal("5.00")),
            new TaxSlab(new BigDecimal("800000.00"), new BigDecimal("1200000.00"), new BigDecimal("10.00")),
            new TaxSlab(new BigDecimal("1200000.00"), new BigDecimal("1600000.00"), new BigDecimal("15.00")),
            new TaxSlab(new BigDecimal("1600000.00"), new BigDecimal("2000000.00"), new BigDecimal("20.00")),
            new TaxSlab(new BigDecimal("2000000.00"), new BigDecimal("2400000.00"), new BigDecimal("25.00")),
            new TaxSlab(new BigDecimal("2400000.00"), null, new BigDecimal("30.00")));

    public TaxResult calculate(TaxRequest request) {
        verifyFinancialYear(request.financialYear());

        BigDecimal gross = money(request.grossSalary());
        BigDecimal other = money(request.otherIncome() == null ? ZERO : request.otherIncome());
        BigDecimal totalIncome = money(gross.add(other));
        BigDecimal taxableIncome = money(totalIncome.subtract(STANDARD_DEDUCTION).max(ZERO));

        List<SlabResult> slabs = calculateSlabs(taxableIncome);
        BigDecimal slabTax = money(slabs.stream().map(SlabResult::tax).reduce(ZERO, BigDecimal::add));
        BigDecimal rebate = taxableIncome.compareTo(REBATE_LIMIT) <= 0 ? slabTax : ZERO;
        BigDecimal taxAfterRebate = money(slabTax.subtract(rebate));
        BigDecimal cess = percentageOf(taxAfterRebate, CESS_RATE);
        BigDecimal totalTax = money(taxAfterRebate.add(cess));

        BigDecimal monthlyTds = totalTax.divide(MONTHS_IN_YEAR, 2, RoundingMode.HALF_UP);
        BigDecimal effectiveRate = totalIncome.signum() == 0
                ? ZERO
                : totalTax.multiply(HUNDRED).divide(totalIncome, 2, RoundingMode.HALF_UP);

        return new TaxResult(
                request.financialYear(), gross, other, totalIncome, taxableIncome,
                slabs, slabTax, rebate, taxAfterRebate, cess, totalTax, monthlyTds, effectiveRate);
    }

    private List<SlabResult> calculateSlabs(BigDecimal taxableIncome) {
        return SLABS.stream()
                .map(slab -> {
                    BigDecimal slice = taxableSlice(taxableIncome, slab);
                    return new SlabResult(slab.from(), slab.to(), slab.rate(), percentageOf(slice, slab.rate()));
                })
                .toList();
    }

    private BigDecimal taxableSlice(BigDecimal taxableIncome, TaxSlab slab) {
        BigDecimal upperBound = slab.to() == null ? taxableIncome : taxableIncome.min(slab.to());
        return upperBound.subtract(slab.from()).max(ZERO);
    }

    private BigDecimal percentageOf(BigDecimal amount, BigDecimal ratePercent) {
        return amount.multiply(ratePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private void verifyFinancialYear(String financialYear) {
        int start = Integer.parseInt(financialYear.substring(0, 4));
        int ending = Integer.parseInt(financialYear.substring(5, 7));
        if ((start + 1) % 100 != ending) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "financialYear must contain consecutive years");
        }
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private record TaxSlab(BigDecimal from, BigDecimal to, BigDecimal rate) {
    }
}
