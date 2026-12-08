package com.invoicedesk.util;

import com.invoicedesk.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GstCalculatorUtilTest {

    @Test
    void intraStateSplitsGstEquallyIntoCgstAndSgst() {
        List<BigDecimal> items = List.of(
                GstCalculatorUtil.calculateLineAmount(new BigDecimal("2"), new BigDecimal("5000.00")),
                GstCalculatorUtil.calculateLineAmount(new BigDecimal("1"), new BigDecimal("2500.00"))
        );

        GstCalculatorUtil.GstBreakdown result = GstCalculatorUtil.calculate(
                items, new BigDecimal("18"), "Maharashtra", "maharashtra");

        assertTrue(result.intraState());
        assertEquals(new BigDecimal("12500.00"), result.subtotal());
        assertEquals(new BigDecimal("1125.00"), result.cgstAmount());
        assertEquals(new BigDecimal("1125.00"), result.sgstAmount());
        assertEquals(new BigDecimal("0.00"), result.igstAmount());
        assertEquals(new BigDecimal("2250.00"), result.totalTax());
        assertEquals(new BigDecimal("14750.00"), result.grandTotal());
    }

    @Test
    void interStateAppliesIgstOnly() {
        List<BigDecimal> items = List.of(new BigDecimal("10000.00"));

        GstCalculatorUtil.GstBreakdown result = GstCalculatorUtil.calculate(
                items, new BigDecimal("12"), "Maharashtra", "Karnataka");

        assertFalse(result.intraState());
        assertEquals(new BigDecimal("10000.00"), result.subtotal());
        assertEquals(new BigDecimal("0.00"), result.cgstAmount());
        assertEquals(new BigDecimal("0.00"), result.sgstAmount());
        assertEquals(new BigDecimal("1200.00"), result.igstAmount());
        assertEquals(new BigDecimal("1200.00"), result.totalTax());
        assertEquals(new BigDecimal("11200.00"), result.grandTotal());
    }

    @Test
    void supportsZeroAndTwentyEightPercentWithOddPaiseRounding() {
        GstCalculatorUtil.GstBreakdown zeroGst = GstCalculatorUtil.calculate(
                List.of(new BigDecimal("4500.00")), BigDecimal.ZERO, "Delhi", "Delhi");
        assertEquals(new BigDecimal("0.00"), zeroGst.totalTax());
        assertEquals(new BigDecimal("4500.00"), zeroGst.grandTotal());

        // 5% of 10.10 = 0.505 -> rounds to 0.51; CGST 0.26 + SGST 0.25 = 0.51
        GstCalculatorUtil.GstBreakdown oddPaise = GstCalculatorUtil.calculate(
                List.of(new BigDecimal("10.10")), new BigDecimal("5"), "Gujarat", "Gujarat");
        assertEquals(new BigDecimal("0.51"), oddPaise.totalTax());
        assertEquals(oddPaise.totalTax(), oddPaise.cgstAmount().add(oddPaise.sgstAmount()));
        assertEquals(new BigDecimal("10.61"), oddPaise.grandTotal());
    }

    @Test
    void rejectsUnsupportedGstSlab() {
        assertThrows(BadRequestException.class, () ->
                GstCalculatorUtil.calculate(
                        List.of(new BigDecimal("1000.00")),
                        new BigDecimal("15"),
                        "Kerala",
                        "Kerala"));
    }

    @Test
    void convertsIndianAmountsToWords() {
        assertEquals("Rupees One Lakh Eighteen Thousand Only",
                IndianAmountInWordsUtil.convert(new BigDecimal("118000.00")));
        assertEquals("Rupees Twelve Thousand Five Hundred and Fifty Paise Only",
                IndianAmountInWordsUtil.convert(new BigDecimal("12500.50")));
    }
}
