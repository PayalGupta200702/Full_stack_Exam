package com.arena.common.dto;

import java.math.BigDecimal;

public record PitchDTO(
        Long id,
        String companyName,
        BigDecimal askAmount,
        BigDecimal equityOffered,
        BigDecimal annualRevenue,
        String summary) {

    public PitchDTO withId(Long newId) {
        return new PitchDTO(newId, companyName, askAmount, equityOffered, annualRevenue, summary);
    }
}
