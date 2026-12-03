package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pitches")
public class Pitch {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "startup_id")
    private Startup startup;
    private String title;
    @Column(precision = 19, scale = 2) private BigDecimal askAmount;
    @Column(precision = 19, scale = 2) private BigDecimal askEquityPercent;
    private Instant createdAt = Instant.now();

    @JsonIgnore @OneToMany(mappedBy = "pitch", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Offer> offers = new ArrayList<>();
    @JsonIgnore @OneToMany(mappedBy = "pitch", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AudienceVote> votes = new ArrayList<>();

    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Startup getStartup() { return startup; } public void setStartup(Startup s) { this.startup = s; }
    public String getTitle() { return title; } public void setTitle(String t) { this.title = t; }
    public BigDecimal getAskAmount() { return askAmount; } public void setAskAmount(BigDecimal v) { this.askAmount = v; }
    public BigDecimal getAskEquityPercent() { return askEquityPercent; } public void setAskEquityPercent(BigDecimal v) { this.askEquityPercent = v; }
    public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant v) { this.createdAt = v; }
    public List<Offer> getOffers() { return offers; } public void setOffers(List<Offer> o) { this.offers = o; }
    public List<AudienceVote> getVotes() { return votes; } public void setVotes(List<AudienceVote> v) { this.votes = v; }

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
