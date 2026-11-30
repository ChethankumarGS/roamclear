package com.roamclear.api.model;

import javax.persistence.*;

/** Inter-operator tariff rate (EUR) per visited carrier + service, effective-dated. */
@Entity
@Table(name = "tariffs", uniqueConstraints = @UniqueConstraint(columnNames = {"visitedCarrier", "service"}))
public class TariffEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String visitedCarrier;
    @Column(nullable = false)
    private String service;
    @Column(nullable = false)
    private String unit;          // PER_MIN | PER_MSG | PER_MB
    @Column(nullable = false)
    private double rateEur;
    @Column(nullable = false)
    private String effectiveFrom;

    protected TariffEntity() {}

    public TariffEntity(String visitedCarrier, String service, String unit, double rateEur, String effectiveFrom) {
        this.visitedCarrier = visitedCarrier;
        this.service = service;
        this.unit = unit;
        this.rateEur = rateEur;
        this.effectiveFrom = effectiveFrom;
    }

    public Long getId() { return id; }
    public String getVisitedCarrier() { return visitedCarrier; }
    public String getService() { return service; }
    public String getUnit() { return unit; }
    public double getRateEur() { return rateEur; }
    public String getEffectiveFrom() { return effectiveFrom; }
}
