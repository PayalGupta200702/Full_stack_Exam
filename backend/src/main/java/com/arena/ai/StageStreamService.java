package com.arena.ai;

import com.arena.ai.AiOrchestratorService.AiTurn;
import com.arena.ai.PersonaConfig.Persona;
import com.arena.common.OfferChangedEvent;
import com.arena.common.dto.OfferDTO;
import com.arena.common.dto.PitchDTO;
import com.arena.common.dto.TurnEventDTO;
import com.arena.common.dto.VoteTallyDTO;
import com.arena.finance.DealPersistenceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Holds live stage state (turns, statuses, emitters) and broadcasts it over SSE.
 * Persistent data (pitches, offers, votes, private notes) goes through DealPersistenceService.
 * SSE event names: snapshot, turn, offer, status, vote, end.
 */
@Service
public class StageStreamService {

    private static final Logger log = LoggerFactory.getLogger(StageStreamService.class);

    static class Session {
        volatile PitchDTO pitch;
        final List<TurnEventDTO> turns = new CopyOnWriteArrayList<>();
        final Map<String, String> statuses = new ConcurrentHashMap<>();
        final Set<String> out = ConcurrentHashMap.newKeySet();
        final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
        final ReentrantLock lock = new ReentrantLock();
        final AtomicInteger seq = new AtomicInteger();
        volatile String lastSpeakerId;
        volatile boolean ended;

        Session(PitchDTO pitch) {
            this.pitch = pitch;
        }
    }

    private final AiOrchestratorService orchestrator;
    private final PersonaConfig personas;
    private final DealPersistenceService deals;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<Long, Session> sessions = new ConcurrentHashMap<>();

    public StageStreamService(AiOrchestratorService orchestrator, PersonaConfig personas, DealPersistenceService deals) {
        this.orchestrator = orchestrator;
        this.personas = personas;
        this.deals = deals;
    }

    // ---------- Pitch lifecycle ----------

    public PitchDTO createPitch(PitchDTO in) {
        PitchDTO saved = deals.createPitch(in);
        Session s = new Session(saved);
        personas.all().forEach(p -> s.statuses.put(p.id(), "Listening"));
        sessions.put(saved.id(), s);
        return saved;
    }

    public PitchDTO updatePitch(Long id, PitchDTO in) {
        Session s = require(id);
        s.pitch = deals.updatePitch(id, in);
        return s.pitch;
    }

    public PitchDTO getPitch(Long id) {
        return require(id).pitch;
    }

    public List<TurnEventDTO> getTurns(Long id) {
        return List.copyOf(require(id).turns);
    }

    // ---------- SSE ----------

    public SseEmitter subscribe(Long id) {
        Session s = require(id);
        SseEmitter em = new SseEmitter(30 * 60_000L);
        s.emitters.add(em);
        Runnable remove = () -> s.emitters.remove(em);
        em.onCompletion(remove);
        em.onTimeout(remove);
        em.onError(e -> remove.run());

        Map<String, Object> snap = new HashMap<>();
        snap.put("pitch", s.pitch);
        snap.put("turns", s.turns);
        snap.put("offers", deals.listOffers(id));
        snap.put("statuses", new HashMap<>(s.statuses));
        snap.put("votes", deals.tally(id));
        snap.put("ended", s.ended);
        send(em, "snapshot", snap);
        return em;
    }

    private boolean send(SseEmitter em, String name, Object data) {
        try {
            em.send(SseEmitter.event().name(name).data(data, MediaType.APPLICATION_JSON));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void broadcast(Session s, String name, Object data) {
        for (SseEmitter em : s.emitters) {
            if (!send(em, name, data)) {
                s.emitters.remove(em);
            }
        }
    }

    /** Offers countered/accepted through the REST API are pushed to everyone watching. */
    @EventListener
    public void onOfferChanged(OfferChangedEvent e) {
        Session s = sessions.get(e.pitchId());
        if (s != null) {
            broadcast(s, "offer", e.offer());
        }
    }

    // ---------- Turns ----------

    public TurnEventDTO founderReply(Long id, String message) {
        Session s = require(id);
        if (s.ended) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pitch has ended");
        }
        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply message is required");
        }
        TurnEventDTO ev = event(s, "FOUNDER_REPLY", "founder", "Founder", "Founder", message.trim(), null, null);
        s.turns.add(ev);
        broadcast(s, "turn", ev);
        triggerTurn(id, message.trim());
        return ev;
    }

    /** Runs the next investor turn in the background. Results arrive over SSE. */
    public void triggerTurn(Long id, String founderReply) {
        Session s = require(id);
        if (s.ended) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pitch has ended");
        }
        executor.submit(() -> runTurn(s, founderReply));
    }

    private void runTurn(Session s, String founderReply) {
        s.lock.lock();
        try {
            if (s.ended) {
                return;
            }
            Persona speaker = orchestrator.pickNext(s.lastSpeakerId, s.out);
            if (speaker == null) {
                endPitch(s.pitch.id());
                return;
            }
            s.statuses.replaceAll((k, v) -> "Questioning".equals(v) ? "Listening" : v);
            broadcast(s, "status", statusPayload(s, speaker.id()));

            AiTurn t = orchestrator.generate(speaker, s.pitch, s.turns, founderReply);
            s.lastSpeakerId = speaker.id();

            String type = "QUESTION";
            OfferDTO offer = null;
            switch (t.action()) {
                case "MAKE_OFFER" -> {
                    type = "OFFER";
                    offer = deals.createOffer(s.pitch.id(), speaker.id(), speaker.name(), t.offerAmount(),
                            t.equityPercent(), t.royaltyMultiple(), null, false);
                    s.statuses.put(speaker.id(), "Offer Made");
                }
                case "GO_OUT" -> {
                    type = "OUT";
                    s.out.add(speaker.id());
                    s.statuses.put(speaker.id(), "Out");
                }
                default -> s.statuses.put(speaker.id(), "Questioning");
            }

            TurnEventDTO ev = event(s, type, speaker.id(), speaker.name(), speaker.archetype(),
                    t.publicDialogue(), t.action(), offer);
            s.turns.add(ev);
            deals.saveNote(s.pitch.id(), ev.seq(), speaker.id(), speaker.name(), speaker.archetype(),
                    t.action(), t.privateAssessment());

            broadcast(s, "turn", ev);
            if (offer != null) {
                broadcast(s, "offer", offer);
            }
            broadcast(s, "status", statusPayload(s, null));

            if (s.out.size() >= personas.all().size()) {
                endPitch(s.pitch.id());
            }
        } catch (Exception e) {
            log.error("Turn failed for pitch {}", s.pitch.id(), e);
        } finally {
            s.lock.unlock();
        }
    }

    private TurnEventDTO event(Session s, String type, String speakerId, String speakerName, String archetype,
                               String dialogue, String action, OfferDTO offer) {
        return new TurnEventDTO(s.pitch.id(), s.seq.incrementAndGet(), type, speakerId, speakerName, archetype,
                dialogue, action, offer, Instant.now().toString());
    }

    private Map<String, Object> statusPayload(Session s, String speakerId) {
        Map<String, Object> m = new HashMap<>();
        m.put("speakerId", speakerId);
        m.put("statuses", new HashMap<>(s.statuses));
        return m;
    }

    // ---------- Votes ----------

    public VoteTallyDTO vote(Long id, String choice, String voterId) {
        Session s = require(id);
        VoteTallyDTO t = deals.saveVote(id, voterId, choice);
        broadcast(s, "vote", t);
        return t;
    }

    public VoteTallyDTO getVotes(Long id) {
        require(id);
        return deals.tally(id);
    }

    // ---------- End ----------

    public void endPitch(Long id) {
        Session s = require(id);
        if (s.ended) {
            return;
        }
        s.ended = true;
        deals.markEnded(id);
        broadcast(s, "end", Map.of("pitchId", id));
    }

    private Session require(Long id) {
        Session s = sessions.get(id);
        if (s == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pitch " + id + " not found");
        }
        return s;
    }
}
