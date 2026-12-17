package com.taxease.tax.dto;
import java.math.BigDecimal;
public record SlabResponse(BigDecimal fromIncome, BigDecimal toIncome, BigDecimal rate, BigDecimal tax) { }
