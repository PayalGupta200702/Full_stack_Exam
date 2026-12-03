package com.arena.finance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FinancialMathServiceTest {
    private final FinancialMathService svc = new FinancialMathService();

    private static BigDecimal bd(String s) { return new BigDecimal(s); }

    @Test
    void impliedValuation() {
        assertEquals(bd("1000000.00"), svc.impliedValuation(bd("100000"), bd("10")));
    }

    @Test
    void impliedValuationRoundsHalfUp() {
        assertEquals(bd("333333.33"), svc.impliedValuation(bd("10000"), bd("3")));
        assertEquals(bd("1428571.43"), svc.impliedValuation(bd("100000"), bd("7")));
    }

    @Test
    void impliedValuationRejectsZeroEquity() {
        assertThrows(IllegalArgumentException.class, () -> svc.impliedValuation(bd("1000"), BigDecimal.ZERO));
    }

    @Test
    void dilution() {
        BigDecimal after = svc.founderStakeAfter(bd("100"), bd("10"));
        assertEquals(bd("90.00"), after);
        assertEquals(bd("10.00"), svc.founderDilutionPoints(bd("100"), after));
        // founder already diluted to 60%, new 20% round -> 48%
        assertEquals(bd("48.00"), svc.founderStakeAfter(bd("60"), bd("20")));
    }

    @Test
    void royalty() {
        BigDecimal total = svc.royaltyTotal(bd("50000"), bd("1.5"));
        assertEquals(bd("75000.00"), total);
        assertEquals(bd("25.00"), svc.royaltyPerUnit(total, 1000L, 3));
        assertEquals(bd("10.00"), svc.royaltyRevenuePercent(total, bd("250000"), 3));
        assertNull(svc.royaltyPerUnit(total, null, 3));
        assertNull(svc.royaltyRevenuePercent(total, BigDecimal.ZERO, 3));
    }

    @Test
    void equityMetricsBundle() {
        var m = svc.equityMetrics(bd("100000"), bd("10"), bd("100"));
        assertEquals(bd("1000000.00"), m.impliedValuation());
        assertEquals(bd("900000.00"), m.preMoneyValuation());
        assertEquals(bd("90.00"), m.founderStakeAfter());
        assertEquals(bd("10.00"), m.founderDilutionPoints());
        assertNull(m.royaltyTotal());
    }
}
