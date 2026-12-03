package com.arena.finance;

import com.arena.finance.entity.Pitch;
import com.arena.finance.entity.Startup;
import com.arena.finance.repository.PitchRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Dev convenience: inserts one Startup + Pitch (id 1) so the offer endpoints can be tried immediately. */
@Component
@ConditionalOnProperty(name = "arena.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {
    private final PitchRepository pitches;

    public DemoDataSeeder(PitchRepository pitches) { this.pitches = pitches; }

    @Override
    public void run(String... args) {
        if (pitches.count() > 0) return;
        Startup s = new Startup();
        s.setName("EcoCharge");
        s.setSector("CleanTech");
        s.setAnnualRevenue(new BigDecimal("250000.00"));
        s.setUnitsSoldPerYear(1000L);
        s.setFounderOwnershipPercent(new BigDecimal("100.00"));
        Pitch p = new Pitch();
        p.setStartup(s);
        p.setTitle("EcoCharge - solar phone chargers");
        p.setAskAmount(new BigDecimal("100000.00"));
        p.setAskEquityPercent(new BigDecimal("10.00"));
        pitches.save(p);
    }
}
