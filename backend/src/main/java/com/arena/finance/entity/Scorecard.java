package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "scorecards")
public class Scorecard {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "pitch_id", unique = true)
    private Pitch pitch;
    private String outcome;
    private long investVotes;
    private long passVotes;
    @Column(length = 4000) private String moderatorFeedback;
    private Instant generatedAt = Instant.now();

    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Pitch getPitch() { return pitch; } public void setPitch(Pitch p) { this.pitch = p; }
    public String getOutcome() { return outcome; } public void setOutcome(String v) { this.outcome = v; }
    public long getInvestVotes() { return investVotes; } public void setInvestVotes(long v) { this.investVotes = v; }
    public long getPassVotes() { return passVotes; } public void setPassVotes(long v) { this.passVotes = v; }
    public String getModeratorFeedback() { return moderatorFeedback; } public void setModeratorFeedback(String v) { this.moderatorFeedback = v; }
    public Instant getGeneratedAt() { return generatedAt; } public void setGeneratedAt(Instant v) { this.generatedAt = v; }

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
