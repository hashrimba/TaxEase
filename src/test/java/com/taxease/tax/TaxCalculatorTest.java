package com.taxease.tax;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.taxease.tax.dto.TaxRequest;
import com.taxease.tax.service.TaxCalculator;
import com.taxease.tax.service.TaxResult;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TaxCalculatorTest {
    private final TaxCalculator calculator = new TaxCalculator();
    @Test void calculatesFirstAssignmentExample() {
        TaxResult result = calculation("1800000", "50000");
        money("1775000", result.taxableIncome()); money("155000", result.slabTax()); money("6200", result.cess());
        money("161200", result.totalTax()); money("13433.33", result.monthlyTds()); money("8.71", result.effectiveTaxRate());
    }
    @Test void calculatesSecondAssignmentExample() {
        TaxResult result = calculation("1280000", "0");
        money("1205000", result.taxableIncome()); money("60750", result.slabTax()); money("63180", result.totalTax()); money("4.94", result.effectiveTaxRate());
    }
    @Test void rebatesWhenTaxableIncomeIsAtMostTwelveLakh() {
        TaxResult result = calculation("1250000", "0");
        money("1175000", result.taxableIncome()); money("57500", result.slabTax()); money("57500", result.rebate()); money("0", result.totalTax());
    }
    @Test void leavesTaxableIncomeAtZeroAfterDeduction() {
        TaxResult result = calculation("60000", "0"); money("0", result.taxableIncome()); money("0", result.totalTax());
    }
    @Test void acceptsZeroIncomeAndProducesZeroEffectiveRate() {
        TaxResult result = calculation("0", "0"); money("0", result.totalIncome()); money("0", result.effectiveTaxRate());
    }
    @Test void doesNotApplyOptionalMarginalRelief() {
        TaxResult result = calculation("1275000.01", "0"); money("1200000.01", result.taxableIncome()); money("60000", result.slabTax()); money("62400", result.totalTax());
    }
    private TaxResult calculation(String gross, String other) { return calculator.calculate(new TaxRequest(new BigDecimal(gross), new BigDecimal(other), "2026-27")); }
    private void money(String expected, BigDecimal actual) { assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> expected + " != " + actual); }
}
