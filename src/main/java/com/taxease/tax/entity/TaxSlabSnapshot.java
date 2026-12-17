package com.taxease.tax.entity;

import com.taxease.tax.service.SlabResult;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name = "tax_calculation_slabs")
public class TaxSlabSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "calculation_id", nullable = false) private TaxCalculation calculation;
    @Column(name = "slab_order", nullable = false) private int slabOrder;
    @Column(name = "from_income", nullable = false, precision = 19, scale = 2) private BigDecimal fromIncome;
    @Column(name = "to_income", precision = 19, scale = 2) private BigDecimal toIncome;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal rate;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal tax;
    protected TaxSlabSnapshot() { }
    TaxSlabSnapshot(TaxCalculation calculation, int order, SlabResult source) {
        this.calculation = calculation; this.slabOrder = order; this.fromIncome = source.fromIncome();
        this.toIncome = source.toIncome(); this.rate = source.rate(); this.tax = source.tax();
    }
    public BigDecimal getFromIncome() { return fromIncome; } public BigDecimal getToIncome() { return toIncome; }
    public BigDecimal getRate() { return rate; } public BigDecimal getTax() { return tax; }
}
