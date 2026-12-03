package com.arena.common.dto;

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
