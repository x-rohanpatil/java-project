package com.invoicedesk.util;

import com.invoicedesk.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

/**
 * Pure calculation utility for Indian GST breakdowns using BigDecimal with 2-decimal HALF_UP rounding.
 */
public final class GstCalculatorUtil {

    public static final Set<BigDecimal> ALLOWED_GST_RATES = Set.of(
            new BigDecimal("0"),
            new BigDecimal("5"),
            new BigDecimal("12"),
            new BigDecimal("18"),
            new BigDecimal("28")
    );

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");

    private GstCalculatorUtil() {
    }

    public record GstBreakdown(
            BigDecimal gstRate,
            boolean intraState,
            BigDecimal subtotal,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalTax,
            BigDecimal grandTotal
    ) {
    }

    public static BigDecimal normalizeAndValidateGstRate(BigDecimal rawRate) {
        BigDecimal rate = (rawRate == null) ? new BigDecimal("18") : rawRate.stripTrailingZeros();
        boolean valid = ALLOWED_GST_RATES.stream()
                .anyMatch(allowed -> allowed.compareTo(rate) == 0);
        if (!valid) {
            throw new BadRequestException("GST rate must be one of 0, 5, 12, 18, or 28");
        }
        return rate.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateLineAmount(BigDecimal quantity, BigDecimal rate) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Line item quantity must be greater than zero");
        }
        if (rate == null || rate.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Line item rate cannot be negative");
        }
        return quantity.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    public static boolean isIntraState(String freelancerState, String clientState) {
        if (freelancerState == null || clientState == null) {
            return false;
        }
        return freelancerState.trim().equalsIgnoreCase(clientState.trim());
    }

    public static GstBreakdown calculate(
            List<BigDecimal> lineAmounts,
            BigDecimal rawGstRate,
            String freelancerState,
            String clientState) {

        BigDecimal gstRate = normalizeAndValidateGstRate(rawGstRate);
        BigDecimal subtotal = lineAmounts.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalTax = subtotal
                .multiply(gstRate)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);

        boolean intraState = isIntraState(freelancerState, clientState);
        BigDecimal cgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal igst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (intraState) {
            // Split total tax evenly into CGST and SGST so cgst + sgst always equals totalTax
            cgst = totalTax.divide(TWO, 2, RoundingMode.HALF_UP);
            sgst = totalTax.subtract(cgst).setScale(2, RoundingMode.HALF_UP);
        } else {
            igst = totalTax;
        }

        BigDecimal grandTotal = subtotal.add(totalTax).setScale(2, RoundingMode.HALF_UP);
        return new GstBreakdown(gstRate, intraState, subtotal, cgst, sgst, igst, totalTax, grandTotal);
    }
}
