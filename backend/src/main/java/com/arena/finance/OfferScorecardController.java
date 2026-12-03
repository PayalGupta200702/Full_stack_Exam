package com.arena.finance;

import com.arena.common.dto.OfferDTO;
import com.arena.common.dto.ScorecardDTO;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class OfferScorecardController {

    public record CreateOfferRequest(String investorId, String investorName, BigDecimal amount,
                                     BigDecimal equityPercent, BigDecimal royaltyMultiple, Long durationSeconds) {}

    public record CounterRequest(BigDecimal amount, BigDecimal equityPercent, BigDecimal royaltyMultiple) {}

    private final DealPersistenceService deals;

    public OfferScorecardController(DealPersistenceService deals) {
        this.deals = deals;
    }

    @GetMapping("/pitches/{id}/offers")
    public List<OfferDTO> list(@PathVariable Long id) {
        return deals.listOffers(id);
    }

    /** Creates an offer with a server-side expiration deadline (default 5 minutes, 30s to 1h allowed). */
    @PostMapping("/pitches/{id}/offers")
    public OfferDTO create(@PathVariable Long id, @RequestBody CreateOfferRequest r) {
        return deals.createOffer(id, r.investorId(), r.investorName(), r.amount(), r.equityPercent(),
                r.royaltyMultiple(), r.durationSeconds(), true);
    }

    /** Validates the deadline and 0.1% to 100% equity, recalculates the math, sets status COUNTERED. */
    @PostMapping("/offers/{id}/counter")
    public OfferDTO counter(@PathVariable Long id, @RequestBody CounterRequest r) {
        return deals.counter(id, r.amount(), r.equityPercent(), r.royaltyMultiple());
    }

    @PostMapping("/offers/{id}/accept")
    public OfferDTO accept(@PathVariable Long id) {
        return deals.accept(id);
    }

    /** Deal history, private investor notes and audience tallies. */
    @GetMapping("/pitches/{id}/scorecard")
    public ScorecardDTO scorecard(@PathVariable Long id) {
        return deals.buildScorecard(id);
    }
}
