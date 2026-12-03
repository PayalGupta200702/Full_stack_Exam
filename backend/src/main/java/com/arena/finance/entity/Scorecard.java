package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Scorecard {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @OneToOne(optional = false)
    @JsonIgnore
    public Pitch pitch;

    public int audienceInvest;
    public int audiencePass;
    public int sentimentScore;
    public String outcome;
    public Instant generatedAt;

    public Scorecard() {}
}
