package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Pitch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JsonIgnore
    public Startup startup;

    /** LIVE | ENDED | DEAL_CLOSED */
    public String status = "LIVE";

    public Instant createdAt = Instant.now();

    public Instant endedAt;

    public Pitch() {}
}
