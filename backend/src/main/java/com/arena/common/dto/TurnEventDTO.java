package com.arena.common.dto;

/** Public stage event. Private investor assessments are never included here. */
public record TurnEventDTO(
        Long pitchId,
        int seq,
        String type,          // QUESTION | FOUNDER_REPLY | OFFER | OUT
        String speakerId,
        String speakerName,
        String archetype,
        String publicDialogue,
        String action,        // ASK_QUESTION | MAKE_OFFER | GO_OUT | null for founder
        OfferDTO offer,
        String timestamp) {
}
