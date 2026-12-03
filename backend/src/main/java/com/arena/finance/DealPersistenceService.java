package com.arena.finance;

import com.arena.common.OfferChangedEvent;
import com.arena.common.dto.OfferDTO;
import com.arena.common.dto.PitchDTO;
import com.arena.common.dto.ScorecardDTO;
import com.arena.common.dto.VoteTallyDTO;
import com.arena.finance.entity.*;
import com.arena.finance.repository.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

/** Single entry point for everything stored in the database. Used by the REST controller and the live stage. */
@Service
@Transactional
public class DealPersistenceService {

    public static final long DEFAULT_OFFER_SECONDS = 300;
    private static final Set<String> OPEN = Set.of("PENDING", "COUNTERED");

    private final StartupRepository startups;
    private final PitchRepository pitches;
    private final OfferRepository offers;
    private final AudienceVoteRepository votes;
    private final ScorecardRepository scorecards;
    private final InvestorNoteRepository notes;
    private final FinancialMathService math;
    private final ApplicationEventPublisher events;

    public DealPersistenceService(StartupRepository startups, PitchRepository pitches, OfferRepository offers,
                                  AudienceVoteRepository votes, ScorecardRepository scorecards,
                                  InvestorNoteRepository notes, FinancialMathService math,
                                  ApplicationEventPublisher events) {
        this.startups = startups;
        this.pitches = pitches;
        this.offers = offers;
        this.votes = votes;
        this.scorecards = scorecards;
        this.notes = notes;
        this.math = math;
        this.events = events;
    }

    // ---------- Pitch ----------

    public PitchDTO createPitch(PitchDTO in) {
        Startup s = new Startup();
        apply(s, in);
        startups.save(s);
        Pitch p = new Pitch();
        p.startup = s;
        pitches.save(p);
        return toDto(p);
    }

    public PitchDTO updatePitch(Long id, PitchDTO in) {
        Pitch p = requirePitch(id);
        apply(p.startup, in);
        startups.save(p.startup);
        return toDto(p);
    }

    @Transactional(readOnly = true)
    public PitchDTO getPitch(Long id) {
        return toDto(requirePitch(id));
    }

    public void markEnded(Long pitchId) {
        Pitch p = requirePitch(pitchId);
        if (p.endedAt == null) {
            p.endedAt = Instant.now();
            if ("LIVE".equals(p.status)) {
                p.status = "ENDED";
            }
            pitches.save(p);
        }
    }

    private void apply(Startup s, PitchDTO in) {
        s.companyName = (in.companyName() == null || in.companyName().isBlank()) ? "Untitled Startup" : in.companyName().trim();
        s.askAmount = money(in.askAmount());
        s.equityOffered = money(in.equityOffered());
        s.annualRevenue = money(in.annualRevenue());
        String summary = in.summary() == null ? "" : in.summary();
        s.summary = summary.length() > 2000 ? summary.substring(0, 2000) : summary;
    }

    private BigDecimal money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }

    private PitchDTO toDto(Pitch p) {
        Startup s = p.startup;
        return new PitchDTO(p.id, s.companyName, s.askAmount, s.equityOffered, s.annualRevenue, s.summary);
    }

    Pitch requirePitch(Long id) {
        return pitches.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pitch " + id + " not found"));
    }

    // ---------- Offers ----------

    public OfferDTO createOffer(Long pitchId, String investorId, String investorName, BigDecimal amount,
                                BigDecimal equity, BigDecimal royalty, Long durationSeconds, boolean publish) {
        Pitch p = requirePitch(pitchId);
        if (p.endedAt != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pitch has ended");
        }
        long secs = durationSeconds == null ? DEFAULT_OFFER_SECONDS : durationSeconds;
        if (secs < 30 || secs > 3600) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offer deadline must be between 30 and 3600 seconds");
        }
        math.validateAmount(amount);
        math.validateEquity(equity);
        math.validateRoyalty(royalty);

        Offer o = new Offer();
        o.pitch = p;
        o.investorId = (investorId == null || investorId.isBlank()) ? "investor" : investorId;
        o.investorName = (investorName == null || investorName.isBlank()) ? "Investor" : investorName;
        o.amount = amount.setScale(2, RoundingMode.HALF_UP);
        o.equityPercent = equity.setScale(2, RoundingMode.HALF_UP);
        o.royaltyMultiple = royalty == null ? null : royalty.setScale(2, RoundingMode.HALF_UP);
        o.originalAmount = o.amount;
        o.originalEquityPercent = o.equityPercent;
        o.originalRoyaltyMultiple = o.royaltyMultiple;
        o.status = "PENDING";
        o.expiresAt = Instant.now().plusSeconds(secs);
        offers.save(o);

        OfferDTO dto = toDto(o);
        if (publish) {
            events.publishEvent(new OfferChangedEvent(pitchId, dto));
        }
        return dto;
    }

    public OfferDTO counter(Long offerId, BigDecimal amount, BigDecimal equity, BigDecimal royalty) {
        Offer o = requireOffer(offerId);
        requireActionable(o);
        math.validateAmount(amount);
        math.validateEquity(equity);
        math.validateRoyalty(royalty);

        o.amount = amount.setScale(2, RoundingMode.HALF_UP);
        o.equityPercent = equity.setScale(2, RoundingMode.HALF_UP);
        o.royaltyMultiple = royalty == null ? null : royalty.setScale(2, RoundingMode.HALF_UP);
        o.counterCount++;
        o.status = "COUNTERED";
        o.expiresAt = Instant.now().plusSeconds(DEFAULT_OFFER_SECONDS);
        offers.save(o);

        OfferDTO dto = toDto(o);
        events.publishEvent(new OfferChangedEvent(o.pitch.id, dto));
        return dto;
    }

    public OfferDTO accept(Long offerId) {
        Offer o = requireOffer(offerId);
        requireActionable(o);
        o.status = "ACCEPTED";
        offers.save(o);

        Pitch p = o.pitch;
        p.status = "DEAL_CLOSED";
        pitches.save(p);

        for (Offer other : offers.findByPitch_IdOrderByIdAsc(p.id)) {
            if (!other.id.equals(o.id) && OPEN.contains(other.status)) {
                other.status = "WITHDRAWN";
                offers.save(other);
                events.publishEvent(new OfferChangedEvent(p.id, toDto(other)));
            }
        }
        OfferDTO dto = toDto(o);
        events.publishEvent(new OfferChangedEvent(p.id, dto));
        return dto;
    }

    @Transactional(readOnly = true)
    public List<OfferDTO> listOffers(Long pitchId) {
        requirePitch(pitchId);
        return offers.findByPitch_IdOrderByIdAsc(pitchId).stream().map(this::toDto).toList();
    }

    private Offer requireOffer(Long id) {
        return offers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer " + id + " not found"));
    }

    private void requireActionable(Offer o) {
        String st = effectiveStatus(o);
        if ("EXPIRED".equals(st)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer deadline has passed");
        }
        if (!OPEN.contains(st)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer is already " + st);
        }
    }

    private String effectiveStatus(Offer o) {
        return OPEN.contains(o.status) && o.expiresAt.isBefore(Instant.now()) ? "EXPIRED" : o.status;
    }

    public OfferDTO toDto(Offer o) {
        BigDecimal royaltyTotal = math.royaltyTotal(o.amount, o.royaltyMultiple);
        return new OfferDTO(
                o.id, o.pitch.id, o.investorId, o.investorName,
                o.amount, o.equityPercent, o.royaltyMultiple,
                effectiveStatus(o), o.expiresAt.toString(),
                math.impliedValuation(o.amount, o.equityPercent),
                math.preMoneyValuation(o.amount, o.equityPercent),
                math.founderRetainedPercent(o.equityPercent),
                royaltyTotal,
                math.royaltyScenarios(royaltyTotal, o.pitch.startup.annualRevenue),
                o.originalAmount, o.originalEquityPercent, o.originalRoyaltyMultiple,
                o.counterCount);
    }

    // ---------- Private notes + votes ----------

    public void saveNote(Long pitchId, int seq, String investorId, String investorName, String archetype,
                         String action, String assessment) {
        InvestorNote n = new InvestorNote();
        n.pitch = requirePitch(pitchId);
        n.seq = seq;
        n.investorId = investorId;
        n.investorName = investorName;
        n.archetype = archetype;
        n.action = action;
        String a = assessment == null ? "" : assessment;
        n.assessment = a.length() > 1000 ? a.substring(0, 1000) : a;
        notes.save(n);
    }

    public VoteTallyDTO saveVote(Long pitchId, String voterId, String choice) {
        String c = choice == null ? "" : choice.trim().toUpperCase();
        if (!c.equals("INVEST") && !c.equals("PASS")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "choice must be INVEST or PASS");
        }
        Pitch p = requirePitch(pitchId);
        String key = (voterId == null || voterId.isBlank()) ? UUID.randomUUID().toString() : voterId;
        AudienceVote v = votes.findByPitch_IdAndVoterId(pitchId, key).orElseGet(AudienceVote::new);
        v.pitch = p;
        v.voterId = key;
        v.choice = c;
        votes.save(v);
        return tally(pitchId);
    }

    @Transactional(readOnly = true)
    public VoteTallyDTO tally(Long pitchId) {
        List<AudienceVote> all = votes.findByPitch_Id(pitchId);
        int invest = (int) all.stream().filter(v -> "INVEST".equals(v.choice)).count();
        int pass = (int) all.stream().filter(v -> "PASS".equals(v.choice)).count();
        int total = invest + pass;
        return new VoteTallyDTO(invest, pass, total == 0 ? 0 : Math.round(invest * 100f / total));
    }

    // ---------- Scorecard ----------

    public ScorecardDTO buildScorecard(Long pitchId) {
        Pitch p = requirePitch(pitchId);
        List<OfferDTO> deals = listOffers(pitchId);
        VoteTallyDTO t = tally(pitchId);

        Map<String, List<InvestorNote>> byInvestor = new LinkedHashMap<>();
        for (InvestorNote n : notes.findByPitch_IdOrderBySeqAsc(pitchId)) {
            byInvestor.computeIfAbsent(n.investorId, k -> new ArrayList<>()).add(n);
        }
        List<ScorecardDTO.InvestorFeedback> feedback = new ArrayList<>();
        for (List<InvestorNote> list : byInvestor.values()) {
            InvestorNote last = list.get(list.size() - 1);
            feedback.add(new ScorecardDTO.InvestorFeedback(last.investorId, last.investorName, last.archetype,
                    last.action, last.assessment, list.stream().map(x -> x.assessment).toList()));
        }

        String outcome;
        if (deals.stream().anyMatch(d -> "ACCEPTED".equals(d.status()))) {
            outcome = "DEAL_CLOSED";
        } else if (deals.stream().anyMatch(d -> OPEN.contains(d.status()))) {
            outcome = "OPEN_OFFERS";
        } else {
            outcome = "NO_DEAL";
        }

        Scorecard sc = scorecards.findByPitch_Id(pitchId).orElseGet(Scorecard::new);
        sc.pitch = p;
        sc.audienceInvest = t.invest();
        sc.audiencePass = t.pass();
        sc.sentimentScore = t.investPercent();
        sc.outcome = outcome;
        sc.generatedAt = Instant.now();
        scorecards.save(sc);

        return new ScorecardDTO(pitchId, p.startup.companyName, p.status, outcome, feedback, deals,
                t.invest(), t.pass(), t.investPercent(), sc.generatedAt.toString());
    }
}
