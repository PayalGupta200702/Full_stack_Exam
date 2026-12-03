package com.arena.common.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** ASSUMED SHAPE - replace with your locked shared DTO (only OfferScorecardController.toDto() depends on it). */
public record OfferDTO(
        Long id, Long pitchId, String investorPersona,
        String offerType,                 // EQUITY | ROYALTY
        BigDecimal offerAmount, BigDecimal equityPercent, BigDecimal royaltyMultiple,
        Long expiresInSeconds,            // request only (optional)
        Instant expiresAt, String status, String investorNote,
        BigDecimal impliedValuation, BigDecimal preMoneyValuation,
        BigDecimal founderStakeAfter, BigDecimal founderDilutionPoints,
        BigDecimal royaltyTotal, BigDecimal royaltyPerUnit, BigDecimal royaltyRevenuePercent) {}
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
