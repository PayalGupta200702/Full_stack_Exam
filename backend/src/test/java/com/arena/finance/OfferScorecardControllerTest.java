package com.arena.finance;

import com.arena.finance.entity.Offer;
import com.arena.finance.entity.Pitch;
import com.arena.finance.entity.Startup;
import com.arena.finance.repository.OfferRepository;
import com.arena.finance.repository.PitchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OfferScorecardControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PitchRepository pitches;
    @Autowired OfferRepository offers;

    private Long pitchId;

    @BeforeEach
    void setUp() {
        Startup s = new Startup();
        s.setName("TestCo");
        s.setAnnualRevenue(new BigDecimal("250000"));
        s.setUnitsSoldPerYear(1000L);
        Pitch p = new Pitch();
        p.setStartup(s);
        p.setTitle("t");
        pitchId = pitches.save(p).getId();
    }

    private long createEquityOffer() throws Exception {
        MvcResult r = mvc.perform(post("/api/pitches/" + pitchId + "/offers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerAmount\":100000,\"equityPercent\":10,\"investorPersona\":\"Shark\",\"investorNote\":\"strong team\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.impliedValuation").value(1000000.0))
                .andExpect(jsonPath("$.founderDilutionPoints").value(10.0))
                .andReturn();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(r.getResponse().getContentAsString());
        assertTrue(m.find());
        return Long.parseLong(m.group(1));
    }

    @Test
    void createCounterAcceptAndScorecard() throws Exception {
        long id = createEquityOffer();

        mvc.perform(post("/api/offers/" + id + "/counter").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equityPercent\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COUNTERED"))
                .andExpect(jsonPath("$.impliedValuation").value(1428571.43));

        mvc.perform(post("/api/offers/" + id + "/accept"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mvc.perform(get("/api/pitches/" + pitchId + "/scorecard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("DEAL"))
                .andExpect(jsonPath("$.dealHistory.length()").value(1))
                .andExpect(jsonPath("$.investorNotes[0]").value("Shark: strong team"));
    }

    @Test
    void counterRejectsEquityOutOfRange() throws Exception {
        long id = createEquityOffer();
        for (String eq : new String[]{"0.05", "100.5", "0"}) {
            mvc.perform(post("/api/offers/" + id + "/counter").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"equityPercent\":" + eq + "}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void expiredOfferCannotBeCounteredOrAccepted() throws Exception {
        long id = createEquityOffer();
        Offer o = offers.findById(id).orElseThrow();
        o.setExpiresAt(Instant.now().minusSeconds(5));
        offers.save(o);

        mvc.perform(post("/api/offers/" + id + "/counter").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equityPercent\":8}"))
                .andExpect(status().isGone());
        mvc.perform(post("/api/offers/" + id + "/accept"))
                .andExpect(status().isConflict()); // already marked EXPIRED
    }

    @Test
    void createRejectsBadDeadlineAndEquity() throws Exception {
        mvc.perform(post("/api/pitches/" + pitchId + "/offers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerAmount\":1000,\"equityPercent\":10,\"expiresInSeconds\":1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/pitches/" + pitchId + "/offers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerAmount\":1000,\"equityPercent\":150}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/pitches/99999/offers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerAmount\":1000,\"equityPercent\":10}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void royaltyOfferMath() throws Exception {
        mvc.perform(post("/api/pitches/" + pitchId + "/offers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerType\":\"ROYALTY\",\"offerAmount\":50000,\"royaltyMultiple\":1.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.royaltyTotal").value(75000.0))
                .andExpect(jsonPath("$.royaltyPerUnit").value(25.0))
                .andExpect(jsonPath("$.royaltyRevenuePercent").value(10.0));
    }
}
