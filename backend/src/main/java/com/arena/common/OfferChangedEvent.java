package com.arena.common;

import com.arena.common.dto.OfferDTO;

/** Published by the finance side whenever an offer changes, so the live stage can broadcast it. */
public record OfferChangedEvent(Long pitchId, OfferDTO offer) {}
