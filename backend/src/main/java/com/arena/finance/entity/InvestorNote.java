package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/** Private AI investor assessment. Revealed only in the post-pitch scorecard. */
@Entity
public class InvestorNote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JsonIgnore
    public Pitch pitch;

    public int seq;
    public String investorId;
    public String investorName;
    public String archetype;
    public String action;

    @Column(length = 1000)
    public String assessment;

    public InvestorNote() {}
}
