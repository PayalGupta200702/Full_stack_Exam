package com.arena.finance;

import com.arena.common.dto.OfferDTO;
import com.arena.common.dto.ScorecardDTO;
import com.arena.finance.FinancialMathService.DealMetrics;
import com.arena.finance.entity.*;
import com.arena.finance.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class OfferScorecardController {
    private static final long DEFAULT_TTL = 120, MIN_TTL = 10, MAX_TTL = 3600;
    private static final BigDecimal MIN_EQ = new BigDecimal("0.1"), MAX_EQ = new BigDecimal("100");

    private final PitchRepository pitches;
    private final OfferRepository offers;
    private final ScorecardRepository scorecards;
    private final AudienceVoteRepository votes;
    private final FinancialMathService math;

    public OfferScorecardController(PitchRepository pitches, OfferRepository offers, ScorecardRepository scorecards,
                                    AudienceVoteRepository votes, FinancialMathService math) {
        this.pitches = pitches; this.offers = offers; this.scorecards = scorecards;
        this.votes = votes; this.math = math;
    }

    // ---------- POST /api/pitches/{id}/offers ----------
    @PostMapping("/pitches/{id}/offers")
    @Transactional
    public ResponseEntity<OfferDTO> createOffer(@PathVariable Long id, @RequestBody OfferDTO req) {
        Pitch pitch = pitches.findById(id).orElseThrow(() -> notFound("Pitch " + id));
        if (offers.existsByPitchIdAndStatus(id, Offer.Status.ACCEPTED))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A deal is already accepted for this pitch");
        if (req.offerAmount() == null || req.offerAmount().signum() <= 0)
            throw bad("offerAmount must be > 0");

        Offer o = new Offer();
        o.setPitch(pitch);
        o.setInvestorPersona(req.investorPersona());
        o.setInvestorNote(req.investorNote());
        o.setType(parseType(req.offerType()));
        o.setOfferAmount(req.offerAmount());
        o.setEquityPercent(req.equityPercent());
        o.setRoyaltyMultiple(req.royaltyMultiple());
        validateTerms(o);
        o.setExpiresAt(resolveDeadline(req.expiresAt(), req.expiresInSeconds()));
        recalc(o, pitch.getStartup());
        o.setStatus(Offer.Status.PENDING);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(offers.save(o)));
    }

    // ---------- POST /api/offers/{id}/counter ----------
    @PostMapping("/offers/{id}/counter")
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public OfferDTO counter(@PathVariable Long id, @RequestBody OfferDTO req) {
        Offer o = offers.findById(id).orElseThrow(() -> notFound("Offer " + id));
        assertOpen(o);
        if (req.offerAmount() != null) o.setOfferAmount(req.offerAmount());
        if (req.equityPercent() != null) o.setEquityPercent(req.equityPercent());
        if (req.royaltyMultiple() != null) o.setRoyaltyMultiple(req.royaltyMultiple());
        if (req.investorNote() != null) o.setInvestorNote(req.investorNote());
        if (o.getOfferAmount().signum() <= 0) throw bad("offerAmount must be > 0");
        validateTerms(o); // equity 0.1% - 100%
        o.setExpiresAt(resolveDeadline(null, req.expiresInSeconds())); // fresh deadline for the next response
        recalc(o, o.getPitch().getStartup());
        o.setCounterCount(o.getCounterCount() + 1);
        o.setStatus(Offer.Status.COUNTERED);
        return toDto(offers.save(o));
    }

    // ---------- POST /api/offers/{id}/accept ----------
    @PostMapping("/offers/{id}/accept")
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public OfferDTO accept(@PathVariable Long id) {
        Offer o = offers.findById(id).orElseThrow(() -> notFound("Offer " + id));
        assertOpen(o);
        Long pitchId = o.getPitch().getId();
        if (offers.existsByPitchIdAndStatus(pitchId, Offer.Status.ACCEPTED))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A deal is already accepted for this pitch");
        o.setStatus(Offer.Status.ACCEPTED);
        // other open offers on this pitch are closed
        for (Offer other : offers.findByPitchIdAndStatusIn(pitchId, EnumSet.of(Offer.Status.PENDING, Offer.Status.COUNTERED))) {
            if (!other.getId().equals(o.getId())) other.setStatus(Offer.Status.DECLINED);
        }
        return toDto(offers.save(o));
    }

    // ---------- GET /api/pitches/{id}/scorecard ----------
    @GetMapping("/pitches/{id}/scorecard")
    @Transactional
    public ScorecardDTO scorecard(@PathVariable Long id) {
        Pitch pitch = pitches.findById(id).orElseThrow(() -> notFound("Pitch " + id));
        List<Offer> history = offers.findByPitchIdOrderByCreatedAtAsc(id);
        Instant now = Instant.now();
        for (Offer o : history) { // lazily expire stale open offers
            if (isOpen(o) && now.isAfter(o.getExpiresAt())) o.setStatus(Offer.Status.EXPIRED);
        }
        Offer accepted = history.stream().filter(o -> o.getStatus() == Offer.Status.ACCEPTED).findFirst().orElse(null);
        List<String> notes = new ArrayList<>();
        for (Offer o : history) {
            if (o.getInvestorNote() != null && !o.getInvestorNote().isBlank())
                notes.add((o.getInvestorPersona() == null ? "Investor" : o.getInvestorPersona()) + ": " + o.getInvestorNote());
        }
        long invest = votes.countByPitchIdAndVoteType(id, AudienceVote.VoteType.INVEST);
        long pass = votes.countByPitchIdAndVoteType(id, AudienceVote.VoteType.PASS);
        long total = invest + pass;
        BigDecimal pct = total == 0 ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(invest).multiply(new BigDecimal("100"))
                    .divide(BigDecimal.valueOf(total), 2, FinancialMathService.RM);
        String outcome = accepted != null ? "DEAL" : history.isEmpty() ? "NO_OFFERS" : "NO_DEAL";
        String feedback = buildFeedback(pitch, history, accepted, invest, pass, pct);

        Scorecard sc = scorecards.findByPitchId(id).orElseGet(() -> { Scorecard s = new Scorecard(); s.setPitch(pitch); return s; });
        sc.setOutcome(outcome); sc.setInvestVotes(invest); sc.setPassVotes(pass);
        sc.setModeratorFeedback(feedback); sc.setGeneratedAt(now);
        scorecards.save(sc);

        List<OfferDTO> dtos = history.stream().map(this::toDto).toList();
        return new ScorecardDTO(id, pitch.getStartup() == null ? null : pitch.getStartup().getName(), outcome,
                accepted == null ? null : toDto(accepted), dtos, notes, invest, pass, total, pct, feedback);
    }

    // ---------- helpers ----------
    private void validateTerms(Offer o) {
        if (o.getType() == Offer.Type.EQUITY) {
            BigDecimal eq = o.getEquityPercent();
            if (eq == null) throw bad("equityPercent is required for an EQUITY offer");
            if (eq.compareTo(MIN_EQ) < 0 || eq.compareTo(MAX_EQ) > 0)
                throw bad("equityPercent must be between 0.1 and 100");
        } else {
            BigDecimal m = o.getRoyaltyMultiple();
            if (m == null || m.signum() <= 0) throw bad("royaltyMultiple must be > 0 for a ROYALTY offer");
        }
    }

    private void recalc(Offer o, Startup s) {
        BigDecimal founder = s != null && s.getFounderOwnershipPercent() != null ? s.getFounderOwnershipPercent() : new BigDecimal("100.00");
        DealMetrics m = o.getType() == Offer.Type.EQUITY
                ? math.equityMetrics(o.getOfferAmount(), o.getEquityPercent(), founder)
                : math.royaltyMetrics(o.getOfferAmount(), o.getRoyaltyMultiple(),
                    s == null ? null : s.getAnnualRevenue(), s == null ? null : s.getUnitsSoldPerYear(), o.getRepaymentYears());
        o.setImpliedValuation(m.impliedValuation()); o.setPreMoneyValuation(m.preMoneyValuation());
        o.setFounderStakeAfter(m.founderStakeAfter()); o.setFounderDilutionPoints(m.founderDilutionPoints());
        o.setRoyaltyTotal(m.royaltyTotal()); o.setRoyaltyPerUnit(m.royaltyPerUnit());
        o.setRoyaltyRevenuePercent(m.royaltyRevenuePercent());
    }

    private Instant resolveDeadline(Instant explicit, Long ttlSeconds) {
        Instant now = Instant.now();
        if (explicit != null) {
            if (!explicit.isAfter(now)) throw bad("expiresAt must be in the future");
            if (explicit.isAfter(now.plusSeconds(MAX_TTL))) throw bad("expiresAt cannot be more than " + MAX_TTL + " seconds ahead");
            return explicit;
        }
        long ttl = ttlSeconds == null ? DEFAULT_TTL : ttlSeconds;
        if (ttl < MIN_TTL || ttl > MAX_TTL) throw bad("expiresInSeconds must be between " + MIN_TTL + " and " + MAX_TTL);
        return now.plusSeconds(ttl);
    }

    private boolean isOpen(Offer o) {
        return (o.getStatus() == Offer.Status.PENDING || o.getStatus() == Offer.Status.COUNTERED) && o.getExpiresAt() != null;
    }

    /** Offer must be open and the server-side deadline must not have passed. */
    private void assertOpen(Offer o) {
        if (o.getStatus() != Offer.Status.PENDING && o.getStatus() != Offer.Status.COUNTERED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer is " + o.getStatus() + ", not open");
        if (o.getExpiresAt() != null && Instant.now().isAfter(o.getExpiresAt())) {
            o.setStatus(Offer.Status.EXPIRED);
            offers.saveAndFlush(o);
            throw new ResponseStatusException(HttpStatus.GONE, "Offer deadline has expired");
        }
    }

    private String buildFeedback(Pitch p, List<Offer> history, Offer accepted, long invest, long pass, BigDecimal pct) {
        StringBuilder sb = new StringBuilder();
        if (accepted != null) {
            sb.append("Deal closed with ").append(accepted.getInvestorPersona() == null ? "an investor" : accepted.getInvestorPersona())
              .append(" for $").append(accepted.getOfferAmount());
            if (accepted.getType() == Offer.Type.EQUITY)
                sb.append(" at ").append(accepted.getEquityPercent()).append("% (implied valuation $")
                  .append(accepted.getImpliedValuation()).append(", founder dilution ")
                  .append(accepted.getFounderDilutionPoints()).append(" pts).");
            else
                sb.append(" as a royalty deal (repay $").append(accepted.getRoyaltyTotal()).append(").");
        } else if (history.isEmpty()) {
            sb.append("No offers were made for this pitch.");
        } else {
            sb.append("No deal closed after ").append(history.size()).append(" offer(s).");
        }
        long total = invest + pass;
        if (total > 0) sb.append(" Audience: ").append(invest).append(" invest / ").append(pass)
                         .append(" pass (").append(pct).append("% invest).");
        return sb.toString();
    }

    private Offer.Type parseType(String t) {
        if (t == null || t.isBlank()) return Offer.Type.EQUITY;
        try { return Offer.Type.valueOf(t.trim().toUpperCase()); }
        catch (IllegalArgumentException e) { throw bad("offerType must be EQUITY or ROYALTY"); }
    }

    private OfferDTO toDto(Offer o) {
        return new OfferDTO(o.getId(), o.getPitch().getId(), o.getInvestorPersona(), o.getType().name(),
                o.getOfferAmount(), o.getEquityPercent(), o.getRoyaltyMultiple(), null, o.getExpiresAt(),
                o.getStatus().name(), o.getInvestorNote(), o.getImpliedValuation(), o.getPreMoneyValuation(),
                o.getFounderStakeAfter(), o.getFounderDilutionPoints(), o.getRoyaltyTotal(),
                o.getRoyaltyPerUnit(), o.getRoyaltyRevenuePercent());
    }

    private ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private ResponseStatusException notFound(String m) { return new ResponseStatusException(HttpStatus.NOT_FOUND, m + " not found"); }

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
