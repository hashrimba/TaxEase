package com.taxease.invoice.service;

import com.taxease.common.ApiException;
import com.taxease.invoice.dto.InvoiceItemRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class InvoiceCalculator {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal MAX_MONEY = new BigDecimal("99999999999999999.99");
    private static final Set<BigDecimal> ALLOWED_GST_RATES = Set.of(
            new BigDecimal("0"), new BigDecimal("5"), new BigDecimal("12"),
            new BigDecimal("18"), new BigDecimal("28"));

    public Calculation calculate(String sellerStateCode, String customerStateCode, List<InvoiceItemRequest> requests) {
        boolean intraState = sellerStateCode.equals(customerStateCode);
        BigDecimal subTotal = BigDecimal.ZERO;
        BigDecimal totalCgst = BigDecimal.ZERO;
        BigDecimal totalSgst = BigDecimal.ZERO;
        BigDecimal totalIgst = BigDecimal.ZERO;
        List<CalculatedItem> items = new java.util.ArrayList<>();

        for (int index = 0; index < requests.size(); index++) {
            InvoiceItemRequest request = requests.get(index);
            validateGstRate(request.gstRate());
            BigDecimal unitPrice = money(request.unitPrice());
            BigDecimal discountPercent = request.discountPercent() == null ? BigDecimal.ZERO : request.discountPercent();
            BigDecimal lineAmount = money(unitPrice.multiply(BigDecimal.valueOf(request.quantity())));
            if (lineAmount.compareTo(MAX_MONEY) > 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Line amount is too large");
            }
            BigDecimal discountAmount = money(lineAmount.multiply(discountPercent).divide(HUNDRED));
            BigDecimal taxableValue = money(lineAmount.subtract(discountAmount));
            BigDecimal gstAmount = money(taxableValue.multiply(request.gstRate()).divide(HUNDRED));
            BigDecimal cgst = intraState ? money(gstAmount.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP)) : BigDecimal.ZERO.setScale(2);
            BigDecimal sgst = intraState ? money(gstAmount.subtract(cgst)) : BigDecimal.ZERO.setScale(2);
            BigDecimal igst = intraState ? BigDecimal.ZERO.setScale(2) : gstAmount;
            items.add(new CalculatedItem(index + 1, request, unitPrice, money(discountPercent), lineAmount,
                    discountAmount, taxableValue, gstAmount, cgst, sgst, igst));
            subTotal = subTotal.add(taxableValue);
            totalCgst = totalCgst.add(cgst);
            totalSgst = totalSgst.add(sgst);
            totalIgst = totalIgst.add(igst);
        }
        subTotal = money(subTotal);
        totalCgst = money(totalCgst);
        totalSgst = money(totalSgst);
        totalIgst = money(totalIgst);
        BigDecimal unroundedTotal = subTotal.add(totalCgst).add(totalSgst).add(totalIgst);
        if (unroundedTotal.compareTo(MAX_MONEY) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invoice amount is too large");
        }
        BigDecimal grandTotal = unroundedTotal.setScale(0, RoundingMode.HALF_UP).setScale(2);
        if (grandTotal.compareTo(MAX_MONEY) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rounded total is too large");
        }
        return new Calculation(items, subTotal, totalCgst, totalSgst, totalIgst, grandTotal,
                money(grandTotal.subtract(unroundedTotal)));
    }

    private void validateGstRate(BigDecimal rate) {
        if (!ALLOWED_GST_RATES.contains(rate.stripTrailingZeros())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "gstRate must be one of 0, 5, 12, 18 or 28");
        }
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public record Calculation(List<CalculatedItem> items, BigDecimal subTotal, BigDecimal totalCgst,
            BigDecimal totalSgst, BigDecimal totalIgst, BigDecimal grandTotal, BigDecimal roundOff) { }

    public record CalculatedItem(int sortOrder, InvoiceItemRequest request, BigDecimal unitPrice,
            BigDecimal discountPercent, BigDecimal lineAmount, BigDecimal discountAmount,
            BigDecimal taxableValue, BigDecimal gstAmount, BigDecimal cgst, BigDecimal sgst,
            BigDecimal igst) { }
}
