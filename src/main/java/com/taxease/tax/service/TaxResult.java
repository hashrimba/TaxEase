package com.taxease.tax.service;

import java.math.BigDecimal;
import java.util.List;
public record TaxResult(String financialYear, BigDecimal grossSalary, BigDecimal otherIncome, BigDecimal totalIncome,
        BigDecimal taxableIncome, List<SlabResult> slabs, BigDecimal slabTax, BigDecimal rebate,
        BigDecimal taxAfterRebate, BigDecimal cess, BigDecimal totalTax, BigDecimal monthlyTds,
        BigDecimal effectiveTaxRate) { }
