package com.arena.finance;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** All money math: BigDecimal, scale 2, HALF_UP. */
@Service
public class FinancialMathService {
    public static final int SCALE = 2;
    public static final RoundingMode RM = RoundingMode.HALF_UP;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record DealMetrics(BigDecimal impliedValuation, BigDecimal preMoneyValuation,
                              BigDecimal founderStakeAfter, BigDecimal founderDilutionPoints,
                              BigDecimal royaltyTotal, BigDecimal royaltyPerUnit,
                              BigDecimal royaltyRevenuePercent) {}

    /** offerAmount / (equityPercent / 100), computed as offerAmount*100/equityPercent (single rounding). */
    public BigDecimal impliedValuation(BigDecimal offerAmount, BigDecimal equityPercent) {
        if (offerAmount == null || equityPercent == null || equityPercent.signum() <= 0)
            throw new IllegalArgumentException("offerAmount and positive equityPercent required");
        return offerAmount.multiply(HUNDRED).divide(equityPercent, SCALE, RM);
    }

    public BigDecimal preMoneyValuation(BigDecimal impliedValuation, BigDecimal offerAmount) {
        return impliedValuation.subtract(offerAmount).setScale(SCALE, RM);
    }

    /** Founder stake after the round = before * (100 - equity) / 100. */
    public BigDecimal founderStakeAfter(BigDecimal founderBefore, BigDecimal equityPercent) {
        return founderBefore.multiply(HUNDRED.subtract(equityPercent)).divide(HUNDRED, SCALE, RM);
    }

    public BigDecimal founderDilutionPoints(BigDecimal founderBefore, BigDecimal founderAfter) {
        return founderBefore.subtract(founderAfter).setScale(SCALE, RM);
    }

    public BigDecimal royaltyTotal(BigDecimal offerAmount, BigDecimal royaltyMultiple) {
        return offerAmount.multiply(royaltyMultiple).setScale(SCALE, RM);
    }

    /** Deduction per unit sold if the total is repaid evenly over unitsPerYear * years. */
    public BigDecimal royaltyPerUnit(BigDecimal total, Long unitsPerYear, int years) {
        if (unitsPerYear == null || unitsPerYear <= 0 || years <= 0) return null;
        return total.divide(BigDecimal.valueOf(unitsPerYear).multiply(BigDecimal.valueOf(years)), SCALE, RM);
    }

    /** % of annual revenue that must be deducted to repay the total over `years`. */
    public BigDecimal royaltyRevenuePercent(BigDecimal total, BigDecimal annualRevenue, int years) {
        if (annualRevenue == null || annualRevenue.signum() <= 0 || years <= 0) return null;
        return total.multiply(HUNDRED).divide(annualRevenue.multiply(BigDecimal.valueOf(years)), SCALE, RM);
    }

    public DealMetrics equityMetrics(BigDecimal offerAmount, BigDecimal equityPercent, BigDecimal founderBefore) {
        BigDecimal implied = impliedValuation(offerAmount, equityPercent);
        BigDecimal after = founderStakeAfter(founderBefore, equityPercent);
        return new DealMetrics(implied, preMoneyValuation(implied, offerAmount), after,
                founderDilutionPoints(founderBefore, after), null, null, null);
    }

    public DealMetrics royaltyMetrics(BigDecimal offerAmount, BigDecimal multiple, BigDecimal annualRevenue,
                                      Long unitsPerYear, int years) {
        BigDecimal total = royaltyTotal(offerAmount, multiple);
        return new DealMetrics(null, null, null, null, total,
                royaltyPerUnit(total, unitsPerYear, years), royaltyRevenuePercent(total, annualRevenue, years));
    }
}
