package com.arena.finance.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "startups")
public class Startup {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String sector;
    @Column(precision = 19, scale = 2) private BigDecimal annualRevenue;
    private Long unitsSoldPerYear;
    @Column(precision = 19, scale = 2) private BigDecimal founderOwnershipPercent = new BigDecimal("100.00");

    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getName() { return name; } public void setName(String name) { this.name = name; }
    public String getSector() { return sector; } public void setSector(String sector) { this.sector = sector; }
    public BigDecimal getAnnualRevenue() { return annualRevenue; } public void setAnnualRevenue(BigDecimal v) { this.annualRevenue = v; }
    public Long getUnitsSoldPerYear() { return unitsSoldPerYear; } public void setUnitsSoldPerYear(Long v) { this.unitsSoldPerYear = v; }
    public BigDecimal getFounderOwnershipPercent() { return founderOwnershipPercent; } public void setFounderOwnershipPercent(BigDecimal v) { this.founderOwnershipPercent = v; }

import java.math.BigDecimal;

@Entity
public class Startup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String companyName;

    @Column(precision = 19, scale = 2)
    public BigDecimal askAmount;

    @Column(precision = 19, scale = 2)
    public BigDecimal equityOffered;

    @Column(precision = 19, scale = 2)
    public BigDecimal annualRevenue;

    @Column(length = 2000)
    public String summary;

    public Startup() {}

}
