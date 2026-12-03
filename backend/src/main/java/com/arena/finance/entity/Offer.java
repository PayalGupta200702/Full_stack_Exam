package com.arena.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "offers")
public class Offer {
    public enum Type { EQUITY, ROYALTY }
    public enum Status { PENDING, COUNTERED, ACCEPTED, EXPIRED, DECLINED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "pitch_id")
    private Pitch pitch;
    private String investorPersona;
    @Enumerated(EnumType.STRING) private Type type = Type.EQUITY;
    @Enumerated(EnumType.STRING) private Status status = Status.PENDING;
    @Column(precision = 19, scale = 2) private BigDecimal offerAmount;
    @Column(precision = 19, scale = 2) private BigDecimal equityPercent;
    @Column(precision = 19, scale = 2) private BigDecimal royaltyMultiple;
    private int repaymentYears = 3;
    // computed by FinancialMathService
    @Column(precision = 19, scale = 2) private BigDecimal impliedValuation;
    @Column(precision = 19, scale = 2) private BigDecimal preMoneyValuation;
    @Column(precision = 19, scale = 2) private BigDecimal founderStakeAfter;
    @Column(precision = 19, scale = 2) private BigDecimal founderDilutionPoints;
    @Column(precision = 19, scale = 2) private BigDecimal royaltyTotal;
    @Column(precision = 19, scale = 2) private BigDecimal royaltyPerUnit;
    @Column(precision = 19, scale = 2) private BigDecimal royaltyRevenuePercent;
    @Column(length = 2000) private String investorNote; // private investor note
    private int counterCount = 0;
    private Instant createdAt = Instant.now();
    private Instant expiresAt;

    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Pitch getPitch() { return pitch; } public void setPitch(Pitch p) { this.pitch = p; }
    public String getInvestorPersona() { return investorPersona; } public void setInvestorPersona(String v) { this.investorPersona = v; }
    public Type getType() { return type; } public void setType(Type t) { this.type = t; }
    public Status getStatus() { return status; } public void setStatus(Status s) { this.status = s; }
    public BigDecimal getOfferAmount() { return offerAmount; } public void setOfferAmount(BigDecimal v) { this.offerAmount = v; }
    public BigDecimal getEquityPercent() { return equityPercent; } public void setEquityPercent(BigDecimal v) { this.equityPercent = v; }
    public BigDecimal getRoyaltyMultiple() { return royaltyMultiple; } public void setRoyaltyMultiple(BigDecimal v) { this.royaltyMultiple = v; }
    public int getRepaymentYears() { return repaymentYears; } public void setRepaymentYears(int v) { this.repaymentYears = v; }
    public BigDecimal getImpliedValuation() { return impliedValuation; } public void setImpliedValuation(BigDecimal v) { this.impliedValuation = v; }
    public BigDecimal getPreMoneyValuation() { return preMoneyValuation; } public void setPreMoneyValuation(BigDecimal v) { this.preMoneyValuation = v; }
    public BigDecimal getFounderStakeAfter() { return founderStakeAfter; } public void setFounderStakeAfter(BigDecimal v) { this.founderStakeAfter = v; }
    public BigDecimal getFounderDilutionPoints() { return founderDilutionPoints; } public void setFounderDilutionPoints(BigDecimal v) { this.founderDilutionPoints = v; }
    public BigDecimal getRoyaltyTotal() { return royaltyTotal; } public void setRoyaltyTotal(BigDecimal v) { this.royaltyTotal = v; }
    public BigDecimal getRoyaltyPerUnit() { return royaltyPerUnit; } public void setRoyaltyPerUnit(BigDecimal v) { this.royaltyPerUnit = v; }
    public BigDecimal getRoyaltyRevenuePercent() { return royaltyRevenuePercent; } public void setRoyaltyRevenuePercent(BigDecimal v) { this.royaltyRevenuePercent = v; }
    public String getInvestorNote() { return investorNote; } public void setInvestorNote(String v) { this.investorNote = v; }
    public int getCounterCount() { return counterCount; } public void setCounterCount(int v) { this.counterCount = v; }
    public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant v) { this.createdAt = v; }
    public Instant getExpiresAt() { return expiresAt; } public void setExpiresAt(Instant v) { this.expiresAt = v; }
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
