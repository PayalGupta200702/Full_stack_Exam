package com.arena.common.dto;

import java.math.BigDecimal;
import java.util.List;

public record OfferDTO(
        Long id,
        Long pitchId,
        String investorId,
        String investorName,
        BigDecimal amount,
        BigDecimal equityPercent,
        BigDecimal royaltyMultiple,          // nullable
        String status,                       // PENDING | COUNTERED | ACCEPTED | EXPIRED | WITHDRAWN
        String expiresAt,                    // ISO-8601, server-side deadline
        BigDecimal impliedValuation,         // post-money = amount / (equity / 100)
        BigDecimal preMoneyValuation,
        BigDecimal founderRetainedPercent,   // 100 - equity
        BigDecimal royaltyTotal,             // amount * royaltyMultiple
        List<RoyaltyScenario> royaltyScenarios,
        BigDecimal originalAmount,
        BigDecimal originalEquityPercent,
        BigDecimal originalRoyaltyMultiple,
        int counterCount) {

    public record RoyaltyScenario(
            BigDecimal revenueSharePercent,
            BigDecimal annualDeduction,
            BigDecimal yearsToRepay) {}
}
