package com.arena.ai;

import com.arena.ai.PersonaConfig.Persona;
import com.arena.common.dto.PitchDTO;
import com.arena.common.dto.TurnEventDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
public class AiOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(AiOrchestratorService.class);
    private static final Set<String> ACTIONS = Set.of("ASK_QUESTION", "MAKE_OFFER", "GO_OUT");
    private static final BigDecimal MIN_EQUITY = new BigDecimal("0.1");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record AiTurn(Persona persona, String publicDialogue, String privateAssessment, String action,
                         BigDecimal offerAmount, BigDecimal equityPercent, BigDecimal royaltyMultiple) {}

    private static final String[] QUESTIONS = {
            "Walk me through your recurring revenue, monthly churn and customer acquisition cost.",
            "Who is your customer and why would they choose your brand over the alternatives?",
            "What is the technical moat here, and what happens if a big player copies you?",
            "What are your gross margins, and how fast does a sale turn into cash?",
            "What measurable impact does your product create, and how do you track it?"};

    private static final String[] FOLLOW_UPS = {
            "Anything else on your metrics before I lock in my position?",
            "Tell me one more thing that makes customers loyal.",
            "What is the biggest technical risk in the next 12 months?",
            "How would you use the money in the first 90 days?",
            "How does the mission shape your hiring and growth plans?"};

    private final PersonaConfig personas;
    private final String apiKey;
    private final String model;
    private final String url;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public AiOrchestratorService(PersonaConfig personas,
                                 @Value("${app.llm.api-key:demo}") String apiKey,
                                 @Value("${app.llm.model:claude-sonnet-5-5}") String model,
                                 @Value("${app.llm.url:https://api.anthropic.com/v1/messages}") String url) {
        this.personas = personas;
        this.apiKey = apiKey;
        this.model = model;
        this.url = url;
    }

    /** Fair rotation: next active persona after the last speaker. Null if everyone is out. */
    public Persona pickNext(String lastSpeakerId, Set<String> outIds) {
        List<Persona> all = personas.all();
        int start = 0;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id().equals(lastSpeakerId)) {
                start = i + 1;
            }
        }
        for (int k = 0; k < all.size(); k++) {
            Persona p = all.get((start + k) % all.size());
            if (!outIds.contains(p.id())) {
                return p;
            }
        }
        return null;
    }

    public AiTurn generate(Persona p, PitchDTO pitch, List<TurnEventDTO> history, String founderReply) {
        if (!llmEnabled()) {
            return fallback(p, pitch, history);
        }
        try {
            String text = callLlm(p.systemPrompt(), buildPrompt(p, pitch, history, founderReply));
            return parse(p, pitch, text);
        } catch (Exception e) {
            log.warn("LLM failed for {}, using fallback: {}", p.id(), e.getMessage());
            return fallback(p, pitch, history);
        }
    }

    // ---------- LLM ----------

    private boolean llmEnabled() {
        return apiKey != null && !apiKey.isBlank() && !"demo".equals(apiKey);
    }

    private String buildPrompt(Persona p, PitchDTO pitch, List<TurnEventDTO> history, String founderReply) {
        StringBuilder sb = new StringBuilder();
        sb.append("PITCH\n")
                .append("Company: ").append(pitch.companyName()).append('\n')
                .append("Ask: ").append(pitch.askAmount()).append('\n')
                .append("Equity offered (%): ").append(pitch.equityOffered()).append('\n')
                .append("Annual revenue: ").append(pitch.annualRevenue()).append('\n')
                .append("Summary: ").append(pitch.summary()).append("\n\nTRANSCRIPT (latest last)\n");
        int from = Math.max(0, history.size() - 10);
        for (TurnEventDTO t : history.subList(from, history.size())) {
            sb.append(t.speakerName()).append(": ").append(t.publicDialogue()).append('\n');
        }
        if (founderReply != null && !founderReply.isBlank()) {
            sb.append("\nFounder's latest reply: ").append(founderReply).append('\n');
        }
        sb.append("\nYou are ").append(p.name()).append(" (").append(p.archetype()).append("). ")
                .append("Decide your next move. Return ONLY this JSON:\n")
                .append("{\"publicDialogue\":\"...\",\"privateAssessment\":\"...\",")
                .append("\"action\":\"ASK_QUESTION|MAKE_OFFER|GO_OUT\",")
                .append("\"offerAmount\":number|null,\"equityPercent\":number|null,\"royaltyMultiple\":number|null}\n")
                .append("Only fill the offer numbers when action is MAKE_OFFER. equityPercent must be 0.1 to 100.");
        return sb.toString();
    }

    private String callLlm(String system, String user) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", 600);
        body.put("system", system);
        ArrayNode msgs = body.putArray("messages");
        ObjectNode m = msgs.addObject();
        m.put("role", "user");
        m.put("content", user);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("content-type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new IllegalStateException("LLM HTTP " + res.statusCode());
        }
        return mapper.readTree(res.body()).path("content").path(0).path("text").asText();
    }

    private AiTurn parse(Persona p, PitchDTO pitch, String text) throws Exception {
        int a = text.indexOf('{');
        int b = text.lastIndexOf('}');
        if (a < 0 || b < a) {
            throw new IllegalArgumentException("No JSON in LLM reply");
        }
        JsonNode n = mapper.readTree(text.substring(a, b + 1));
        String dialogue = n.path("publicDialogue").asText("").trim();
        if (dialogue.isEmpty()) {
            throw new IllegalArgumentException("Empty publicDialogue");
        }
        String note = n.path("privateAssessment").asText("").trim();
        String action = n.path("action").asText("ASK_QUESTION").trim().toUpperCase();
        if (!ACTIONS.contains(action)) {
            action = "ASK_QUESTION";
        }

        BigDecimal amount = null, equity = null, royalty = null;
        if ("MAKE_OFFER".equals(action)) {
            amount = dec(n.path("offerAmount"));
            equity = dec(n.path("equityPercent"));
            royalty = dec(n.path("royaltyMultiple"));
            if (amount == null || amount.signum() <= 0) {
                amount = defaultAmount(pitch);
            }
            if (equity == null || equity.compareTo(MIN_EQUITY) < 0 || equity.compareTo(HUNDRED) > 0) {
                equity = defaultEquity(pitch);
            }
            if (royalty != null && royalty.signum() <= 0) {
                royalty = null;
            }
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            equity = equity.setScale(2, RoundingMode.HALF_UP);
            if (royalty != null) {
                royalty = royalty.setScale(2, RoundingMode.HALF_UP);
            }
        }
        return new AiTurn(p, dialogue, note, action, amount, equity, royalty);
    }

    private BigDecimal dec(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        try {
            return new BigDecimal(node.asText().replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------- Deterministic fallback (demo never crashes) ----------

    private AiTurn fallback(Persona p, PitchDTO pitch, List<TurnEventDTO> history) {
        int idx = Math.max(0, personas.all().indexOf(p));
        long round = history.stream().filter(t -> p.id().equals(t.speakerId())).count();

        String action = "ASK_QUESTION";
        if (round == 1) {
            action = switch (idx) {
                case 0, 3, 4 -> "MAKE_OFFER";
                default -> "GO_OUT";
            };
        }

        if ("MAKE_OFFER".equals(action)) {
            BigDecimal amount = defaultAmount(pitch);
            BigDecimal equity = defaultEquity(pitch);
            BigDecimal royalty = null;
            if (idx == 0) {
                equity = equity.add(new BigDecimal("5"));
            } else if (idx == 3) {
                equity = new BigDecimal("5");
                royalty = new BigDecimal("1.5");
            } else {
                amount = amount.multiply(new BigDecimal("0.8"));
            }
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            equity = equity.setScale(2, RoundingMode.HALF_UP);
            String dialogue = "I'm in. I'll put up " + amount + " for " + equity + "% equity"
                    + (royalty != null ? " plus a " + royalty + "x royalty repayment." : ".");
            return new AiTurn(p, dialogue, "Solid answers. Terms are fair for the risk.", action, amount, equity, royalty);
        }
        if ("GO_OUT".equals(action)) {
            return new AiTurn(p, "I'm sorry, this isn't a fit for me. I'm out, but I wish you luck.",
                    "Not enough conviction on fundamentals for my thesis.", action, null, null, null);
        }
        String q = round == 0 ? QUESTIONS[idx % QUESTIONS.length] : FOLLOW_UPS[idx % FOLLOW_UPS.length];
        return new AiTurn(p, q, "Still evaluating. Watching how the founder handles pressure.", action, null, null, null);
    }

    private BigDecimal defaultAmount(PitchDTO pitch) {
        BigDecimal a = pitch.askAmount();
        return (a != null && a.signum() > 0) ? a : new BigDecimal("100000");
    }

    private BigDecimal defaultEquity(PitchDTO pitch) {
        BigDecimal e = pitch.equityOffered();
        return (e != null && e.compareTo(MIN_EQUITY) >= 0 && e.compareTo(HUNDRED) <= 0) ? e : new BigDecimal("10");
    }
}
