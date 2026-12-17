package com.taxease.tax.dto;

import com.taxease.tax.entity.TaxCalculation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record TaxResponse(Long id, String financialYear, BigDecimal grossSalary, BigDecimal otherIncome, BigDecimal totalIncome,
        BigDecimal taxableIncome, List<SlabResponse> slabs, BigDecimal slabTax, BigDecimal rebate,
        BigDecimal taxAfterRebate, BigDecimal cess, BigDecimal totalTax, BigDecimal monthlyTds,
        BigDecimal effectiveTaxRate, Instant calculatedAt) {
    public static TaxResponse from(TaxCalculation value) {
        List<SlabResponse> slabs = value.getSlabs().stream().map(s -> new SlabResponse(
                s.getFromIncome(), s.getToIncome(), s.getRate(), s.getTax())).toList();
        return new TaxResponse(value.getId(), value.getFinancialYear(), value.getGrossSalary(), value.getOtherIncome(),
                value.getTotalIncome(), value.getTaxableIncome(), slabs, value.getSlabTax(), value.getRebate(),
                value.getTaxAfterRebate(), value.getCess(), value.getTotalTax(), value.getMonthlyTds(),
                value.getEffectiveTaxRate(), value.getCalculatedAt());
    }
}
