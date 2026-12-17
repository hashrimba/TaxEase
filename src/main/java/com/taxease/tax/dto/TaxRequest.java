package com.taxease.tax.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record TaxRequest(
        @NotNull @DecimalMin(value = "0.00") @Digits(integer = 16, fraction = 2) BigDecimal grossSalary,
        @DecimalMin(value = "0.00") @Digits(integer = 16, fraction = 2) BigDecimal otherIncome,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}", message = "financialYear must use YYYY-YY") String financialYear) { }
