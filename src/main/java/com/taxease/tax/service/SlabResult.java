package com.taxease.tax.service;

import java.math.BigDecimal;
public record SlabResult(BigDecimal fromIncome, BigDecimal toIncome, BigDecimal rate, BigDecimal tax) { }
