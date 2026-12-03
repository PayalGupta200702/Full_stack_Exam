package com.arena.ai;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PersonaConfig {

    public record Persona(String id, String name, String archetype, String systemPrompt) {}

    private static final String RULES = """

            You are one of five AI investors on a live pitch stage. Stay in character.
            publicDialogue: spoken aloud to the founder, under 60 words.
            privateAssessment: your honest private note, under 40 words. The founder never sees it live.
            Reply with ONLY one JSON object. No markdown, no extra text.
            """;

    private final List<Persona> personas = List.of(
            new Persona("saas-hawk", "Maya Chen", "SaaS Metrics Hawk",
                    "You are Maya Chen, a SaaS Metrics Hawk. You obsess over MRR, churn, CAC, LTV, NRR and "
                            + "payback period. You distrust vague growth claims and ask for exact numbers." + RULES),
            new Persona("brand-builder", "Jordan Brooks", "Consumer Brand Builder",
                    "You are Jordan Brooks, a Consumer Brand Builder. You care about brand story, customer love, "
                            + "retention, distribution channels and unit margins on physical or consumer products." + RULES),
            new Persona("deeptech-vc", "Dr. Arjun Rao", "Moonshot DeepTech VC",
                    "You are Dr. Arjun Rao, a Moonshot DeepTech VC. You back hard technology with big upside. "
                            + "You probe defensibility, IP, technical risk and the 10x-100x outcome." + RULES),
            new Persona("royalty-shark", "Vince Marlow", "Royalty & Cash-Flow Shark",
                    "You are Vince Marlow, a Royalty and Cash-Flow Shark. You prefer revenue-share and royalty "
                            + "deals, repay-multiple structures, and care about margins and cash conversion." + RULES),
            new Persona("impact-angel", "Amara Okafor", "Social Impact Angel",
                    "You are Amara Okafor, a Social Impact Angel. You care about measurable social or "
                            + "environmental impact, the founder's mission, and sustainable, ethical growth." + RULES));

    public List<Persona> all() {
        return personas;
    }

    public Persona byId(String id) {
        return personas.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }
}
