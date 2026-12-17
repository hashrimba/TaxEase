package com.taxease.tax.service;

import com.taxease.tax.dto.TaxRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import com.taxease.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TaxCalculator {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal DEDUCTION = new BigDecimal("75000.00");
    private static final BigDecimal REBATE_LIMIT = new BigDecimal("1200000.00");
    private static final BigDecimal BAND = new BigDecimal("400000.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal[] RATES = {ZERO, new BigDecimal("5.00"), new BigDecimal("10.00"),
        new BigDecimal("15.00"), new BigDecimal("20.00"), new BigDecimal("25.00"), new BigDecimal("30.00")};

    public TaxResult calculate(TaxRequest request) {
        verifyFinancialYear(request.financialYear());
        BigDecimal gross = money(request.grossSalary());
        BigDecimal other = money(request.otherIncome() == null ? ZERO : request.otherIncome());
        BigDecimal totalIncome = money(gross.add(other));
        BigDecimal taxable = money(totalIncome.subtract(DEDUCTION).max(ZERO));
        List<SlabResult> slabs = calculateSlabs(taxable);
        BigDecimal slabTax = money(slabs.stream().map(SlabResult::tax).reduce(ZERO, BigDecimal::add));
        BigDecimal rebate = taxable.compareTo(REBATE_LIMIT) <= 0 ? slabTax : ZERO;
        BigDecimal afterRebate = money(slabTax.subtract(rebate));
        BigDecimal cess = money(afterRebate.multiply(new BigDecimal("4")).divide(HUNDRED));
        BigDecimal totalTax = money(afterRebate.add(cess));
        BigDecimal monthlyTds = money(totalTax.divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP));
        BigDecimal effectiveRate = totalIncome.signum() == 0 ? ZERO : totalTax.multiply(HUNDRED).divide(totalIncome, 2, RoundingMode.HALF_UP);
        return new TaxResult(request.financialYear(), gross, other, totalIncome, taxable, slabs, slabTax, rebate,
                afterRebate, cess, totalTax, monthlyTds, effectiveRate);
    }
    private List<SlabResult> calculateSlabs(BigDecimal taxable) {
        List<SlabResult> result = new ArrayList<>();
        for (int index = 0; index < RATES.length; index++) {
            BigDecimal from = BAND.multiply(BigDecimal.valueOf(index));
            BigDecimal to = index == RATES.length - 1 ? null : from.add(BAND);
            BigDecimal amount = to == null ? taxable.subtract(from).max(ZERO) : taxable.min(to).subtract(from).max(ZERO);
            result.add(new SlabResult(money(from), to == null ? null : money(to), RATES[index],
                    money(amount.multiply(RATES[index]).divide(HUNDRED))));
        }
        return List.copyOf(result);
    }
    private void verifyFinancialYear(String financialYear) {
        int start = Integer.parseInt(financialYear.substring(0, 4));
        int ending = Integer.parseInt(financialYear.substring(5, 7));
        if ((start + 1) % 100 != ending) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "financialYear must contain consecutive years");
        }
    }
    private BigDecimal money(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }
}
