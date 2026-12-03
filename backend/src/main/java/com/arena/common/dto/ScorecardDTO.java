package com.arena.common.dto;

import java.math.BigDecimal;
import java.util.List;

/** ASSUMED SHAPE - replace with your locked shared DTO. */
public record ScorecardDTO(
        Long pitchId, String startupName, String outcome,
        OfferDTO acceptedOffer, List<OfferDTO> dealHistory, List<String> investorNotes,
        long investVotes, long passVotes, long totalVotes, BigDecimal investPercent,
        String moderatorFeedback) {}
import java.util.List;

public record ScorecardDTO(
        Long pitchId,
        String companyName,
        String status,
        String outcome,                         // DEAL_CLOSED | OPEN_OFFERS | NO_DEAL
        List<InvestorFeedback> investorFeedback,
        List<OfferDTO> dealHistory,
        int audienceInvest,
        int audiencePass,
        int audienceSentimentScore,             // % of votes that were INVEST
        String generatedAt) {

    public record InvestorFeedback(
            String investorId,
            String investorName,
            String archetype,
            String finalAction,
            String privateAssessment,
            List<String> allNotes) {}
}
