package com.invoicedesk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Converts a rupee amount into Indian English words (Lakhs and Crores) for tax invoice PDFs.
 */
public final class IndianAmountInWordsUtil {

    private static final String[] UNITS = {
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    };

    private static final String[] TENS = {
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private IndianAmountInWordsUtil() {
    }

    public static String convert(BigDecimal amount) {
        if (amount == null) {
            return "Rupees Zero Only";
        }
        BigDecimal scaled = amount.setScale(2, RoundingMode.HALF_UP);
        long rupees = scaled.longValue();
        int paise = scaled.remainder(BigDecimal.ONE)
                .movePointRight(2)
                .abs()
                .intValue();

        StringBuilder result = new StringBuilder("Rupees ");
        if (rupees == 0) {
            result.append("Zero");
        } else {
            result.append(convertWholeNumber(rupees));
        }

        if (paise > 0) {
            result.append(" and ").append(convertTwoDigits(paise)).append(" Paise");
        }
        result.append(" Only");
        return result.toString();
    }

    private static String convertWholeNumber(long n) {
        StringBuilder sb = new StringBuilder();
        long crores = n / 10_000_000;
        n %= 10_000_000;
        long lakhs = n / 100_000;
        n %= 100_000;
        long thousands = n / 1_000;
        n %= 1_000;
        long hundreds = n / 100;
        long remainder = n % 100;

        if (crores > 0) {
            sb.append(convertWholeNumber(crores)).append(" Crore ");
        }
        if (lakhs > 0) {
            sb.append(convertTwoDigits((int) lakhs)).append(" Lakh ");
        }
        if (thousands > 0) {
            sb.append(convertTwoDigits((int) thousands)).append(" Thousand ");
        }
        if (hundreds > 0) {
            sb.append(UNITS[(int) hundreds]).append(" Hundred ");
        }
        if (remainder > 0) {
            if (!sb.isEmpty()) {
                sb.append("and ");
            }
            sb.append(convertTwoDigits((int) remainder));
        }
        return sb.toString().trim();
    }

    private static String convertTwoDigits(int n) {
        if (n < 20) {
            return UNITS[n];
        }
        int ten = n / 10;
        int unit = n % 10;
        return unit == 0 ? TENS[ten] : TENS[ten] + " " + UNITS[unit];
    }
}
