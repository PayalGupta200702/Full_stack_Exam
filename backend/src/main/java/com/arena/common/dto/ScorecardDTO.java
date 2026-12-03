package com.arena.common.dto;

import java.math.BigDecimal;
import java.util.List;

/** ASSUMED SHAPE - replace with your locked shared DTO. */
public record ScorecardDTO(
        Long pitchId, String startupName, String outcome,
        OfferDTO acceptedOffer, List<OfferDTO> dealHistory, List<String> investorNotes,
        long investVotes, long passVotes, long totalVotes, BigDecimal investPercent,
        String moderatorFeedback) {}
