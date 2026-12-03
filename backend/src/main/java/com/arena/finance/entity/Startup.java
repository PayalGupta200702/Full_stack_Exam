package com.arena.finance.entity;

import jakarta.persistence.*;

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
