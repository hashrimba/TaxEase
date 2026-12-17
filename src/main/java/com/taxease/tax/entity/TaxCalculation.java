package com.taxease.tax.entity;

import com.taxease.tax.service.TaxResult;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tax_calculations")
public class TaxCalculation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "owner_id", nullable = false) private Long ownerId;
    @Column(name = "financial_year", nullable = false, length = 7) private String financialYear;
    @Column(name = "gross_salary", nullable = false, precision = 19, scale = 2) private BigDecimal grossSalary;
    @Column(name = "other_income", nullable = false, precision = 19, scale = 2) private BigDecimal otherIncome;
    @Column(name = "total_income", nullable = false, precision = 19, scale = 2) private BigDecimal totalIncome;
    @Column(name = "taxable_income", nullable = false, precision = 19, scale = 2) private BigDecimal taxableIncome;
    @Column(name = "slab_tax", nullable = false, precision = 19, scale = 2) private BigDecimal slabTax;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal rebate;
    @Column(name = "tax_after_rebate", nullable = false, precision = 19, scale = 2) private BigDecimal taxAfterRebate;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal cess;
    @Column(name = "total_tax", nullable = false, precision = 19, scale = 2) private BigDecimal totalTax;
    @Column(name = "monthly_tds", nullable = false, precision = 19, scale = 2) private BigDecimal monthlyTds;
    @Column(name = "effective_tax_rate", nullable = false, precision = 9, scale = 2) private BigDecimal effectiveTaxRate;
    @Column(name = "calculated_at", nullable = false) private Instant calculatedAt;

    @OneToMany(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("slabOrder ASC") private List<TaxSlabSnapshot> slabs = new ArrayList<>();

    protected TaxCalculation() { }
    public TaxCalculation(Long ownerId, TaxResult result, Instant calculatedAt) {
        this.ownerId = ownerId; this.financialYear = result.financialYear(); this.grossSalary = result.grossSalary();
        this.otherIncome = result.otherIncome(); this.totalIncome = result.totalIncome(); this.taxableIncome = result.taxableIncome();
        this.slabTax = result.slabTax(); this.rebate = result.rebate(); this.taxAfterRebate = result.taxAfterRebate();
        this.cess = result.cess(); this.totalTax = result.totalTax(); this.monthlyTds = result.monthlyTds();
        this.effectiveTaxRate = result.effectiveTaxRate(); this.calculatedAt = calculatedAt;
        for (int i = 0; i < result.slabs().size(); i++) slabs.add(new TaxSlabSnapshot(this, i, result.slabs().get(i)));
    }
    public Long getId() { return id; } public String getFinancialYear() { return financialYear; }
    public BigDecimal getGrossSalary() { return grossSalary; } public BigDecimal getOtherIncome() { return otherIncome; }
    public BigDecimal getTotalIncome() { return totalIncome; } public BigDecimal getTaxableIncome() { return taxableIncome; }
    public BigDecimal getSlabTax() { return slabTax; } public BigDecimal getRebate() { return rebate; }
    public BigDecimal getTaxAfterRebate() { return taxAfterRebate; } public BigDecimal getCess() { return cess; }
    public BigDecimal getTotalTax() { return totalTax; } public BigDecimal getMonthlyTds() { return monthlyTds; }
    public BigDecimal getEffectiveTaxRate() { return effectiveTaxRate; } public Instant getCalculatedAt() { return calculatedAt; }
    public List<TaxSlabSnapshot> getSlabs() { return List.copyOf(slabs); }
}
