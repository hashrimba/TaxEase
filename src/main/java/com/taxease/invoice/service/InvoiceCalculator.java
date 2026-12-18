package com.taxease.invoice.service;

import com.taxease.common.ApiException;
import com.taxease.invoice.dto.InvoiceItemRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Computes line-item GST (CGST/SGST for intra-state, IGST for inter-state) and
 * rounds the final invoice total to the nearest rupee.
 */
@Component
public class InvoiceCalculator {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal MAX_MONEY = new BigDecimal("99999999999999999.99");
    private static final Set<BigDecimal> ALLOWED_GST_RATES = Set.of(
            new BigDecimal("0"), new BigDecimal("5"), new BigDecimal("12"),
            new BigDecimal("18"), new BigDecimal("28"));

    public Calculation calculate(String sellerStateCode, String customerStateCode, List<InvoiceItemRequest> requests) {
        boolean intraState = sellerStateCode.equals(customerStateCode);
        List<CalculatedItem> items = new ArrayList<>(requests.size());

        BigDecimal subTotal = ZERO_MONEY;
        BigDecimal totalCgst = ZERO_MONEY;
        BigDecimal totalSgst = ZERO_MONEY;
        BigDecimal totalIgst = ZERO_MONEY;

        for (int index = 0; index < requests.size(); index++) {
            CalculatedItem item = calculateItem(index + 1, requests.get(index), intraState);
            items.add(item);
            subTotal = subTotal.add(item.taxableValue());
            totalCgst = totalCgst.add(item.cgst());
            totalSgst = totalSgst.add(item.sgst());
            totalIgst = totalIgst.add(item.igst());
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

        BigDecimal roundOff = money(grandTotal.subtract(unroundedTotal));
        return new Calculation(items, subTotal, totalCgst, totalSgst, totalIgst, grandTotal, roundOff);
    }

    private CalculatedItem calculateItem(int sortOrder, InvoiceItemRequest request, boolean intraState) {
        validateGstRate(request.gstRate());

        BigDecimal unitPrice = money(request.unitPrice());
        BigDecimal discountPercent = request.discountPercent() == null ? ZERO_MONEY : money(request.discountPercent());
        BigDecimal lineAmount = money(unitPrice.multiply(BigDecimal.valueOf(request.quantity())));
        if (lineAmount.compareTo(MAX_MONEY) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Line amount is too large");
        }

        BigDecimal discountAmount = money(lineAmount.multiply(discountPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP));
        BigDecimal taxableValue = money(lineAmount.subtract(discountAmount));
        BigDecimal gstAmount = money(taxableValue.multiply(request.gstRate()).divide(HUNDRED, 2, RoundingMode.HALF_UP));

        // Subtract CGST from gstAmount so odd paise are never over-counted by rounding both halves up.
        BigDecimal cgst = intraState ? gstAmount.divide(TWO, 2, RoundingMode.HALF_UP) : ZERO_MONEY;
        BigDecimal sgst = intraState ? money(gstAmount.subtract(cgst)) : ZERO_MONEY;
        BigDecimal igst = intraState ? ZERO_MONEY : gstAmount;

        return new CalculatedItem(
                sortOrder, request, unitPrice, discountPercent,
                lineAmount, discountAmount, taxableValue, gstAmount,
                cgst, sgst, igst);
    }

    private void validateGstRate(BigDecimal rate) {
        if (!ALLOWED_GST_RATES.contains(rate.stripTrailingZeros())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "gstRate must be one of 0, 5, 12, 18 or 28");
        }
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public record Calculation(
            List<CalculatedItem> items,
            BigDecimal subTotal,
            BigDecimal totalCgst,
            BigDecimal totalSgst,
            BigDecimal totalIgst,
            BigDecimal grandTotal,
            BigDecimal roundOff) {
    }

    public record CalculatedItem(
            int sortOrder,
            InvoiceItemRequest request,
            BigDecimal unitPrice,
            BigDecimal discountPercent,
            BigDecimal lineAmount,
            BigDecimal discountAmount,
            BigDecimal taxableValue,
            BigDecimal gstAmount,
            BigDecimal cgst,
            BigDecimal sgst,
            BigDecimal igst) {
    }
}
