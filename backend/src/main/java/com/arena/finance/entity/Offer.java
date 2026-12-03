package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Offer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JsonIgnore
    public Pitch pitch;

    public String investorId;
    public String investorName;

    @Column(precision = 19, scale = 2)
    public BigDecimal amount;

    @Column(precision = 19, scale = 2)
    public BigDecimal equityPercent;

    @Column(precision = 19, scale = 2)
    public BigDecimal royaltyMultiple;

    /** PENDING | COUNTERED | ACCEPTED | WITHDRAWN (EXPIRED is computed from expiresAt) */
    public String status = "PENDING";

    public Instant expiresAt;

    @Column(precision = 19, scale = 2)
    public BigDecimal originalAmount;

    @Column(precision = 19, scale = 2)
    public BigDecimal originalEquityPercent;

    @Column(precision = 19, scale = 2)
    public BigDecimal originalRoyaltyMultiple;

    public int counterCount;

    public Instant createdAt = Instant.now();

    public Offer() {}
}
