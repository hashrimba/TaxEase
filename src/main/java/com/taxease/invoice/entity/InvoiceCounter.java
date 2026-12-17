package com.taxease.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "invoice_counters", uniqueConstraints = @UniqueConstraint(name = "uk_invoice_counter_owner_year", columnNames = {"owner_id", "financial_year"}))
public class InvoiceCounter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_id", nullable = false)
    private Long ownerId;
    @Column(name = "financial_year", nullable = false, length = 7)
    private String financialYear;
    @Column(name = "next_sequence", nullable = false)
    private int nextSequence;

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getFinancialYear() { return financialYear; }
    public void setFinancialYear(String financialYear) { this.financialYear = financialYear; }
    public int getNextSequence() { return nextSequence; }
    public void setNextSequence(int nextSequence) { this.nextSequence = nextSequence; }
}
