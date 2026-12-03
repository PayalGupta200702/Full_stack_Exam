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
