package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audience_votes")
public class AudienceVote {
    public enum VoteType { INVEST, PASS }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "pitch_id")
    private Pitch pitch;
    @Enumerated(EnumType.STRING) private VoteType voteType;
    private String voterId;
    private Instant createdAt = Instant.now();

    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Pitch getPitch() { return pitch; } public void setPitch(Pitch p) { this.pitch = p; }
    public VoteType getVoteType() { return voteType; } public void setVoteType(VoteType v) { this.voteType = v; }
    public String getVoterId() { return voterId; } public void setVoterId(String v) { this.voterId = v; }
    public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant v) { this.createdAt = v; }

@Entity
public class AudienceVote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JsonIgnore
    public Pitch pitch;

    public String voterId;

    /** INVEST | PASS */
    public String choice;

    public AudienceVote() {}
}
