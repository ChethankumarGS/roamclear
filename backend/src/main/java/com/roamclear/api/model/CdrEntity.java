package com.roamclear.api.model;

import javax.persistence.*;

/** CDR row persisted via Hibernate after tariff rating. */
@Entity
@Table(name = "cdrs", indexes = {
        @Index(name = "idx_cdr_carrier_month", columnList = "homeCarrier,visitedCarrier,settlement_month"),
        @Index(name = "idx_cdr_record_id", columnList = "recordId", unique = true)
})
public class CdrEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recordId;
    private String imsi;
    private String msisdn;
    @Column(nullable = false)
    private String homeCarrier;
    @Column(nullable = false)
    private String visitedCarrier;
    @Column(nullable = false)
    private String service;       // VOICE | SMS | DATA
    @Column(nullable = false)
    private String ts;
    @Column(name = "settlement_month", nullable = false) // "month" is reserved in H2/Oracle
    private String month;         // yyyy-MM, derived for settlement rollups
    private long durationSec;
    private long volumeKb;
    private String destCountry;
    private double amountEur;
    private boolean rated;

    protected CdrEntity() {}

    public CdrEntity(String recordId, String imsi, String msisdn, String homeCarrier, String visitedCarrier,
                     String service, String ts, String month, long durationSec, long volumeKb,
                     String destCountry, double amountEur, boolean rated) {
        this.recordId = recordId;
        this.imsi = imsi;
        this.msisdn = msisdn;
        this.homeCarrier = homeCarrier;
        this.visitedCarrier = visitedCarrier;
        this.service = service;
        this.ts = ts;
        this.month = month;
        this.durationSec = durationSec;
        this.volumeKb = volumeKb;
        this.destCountry = destCountry;
        this.amountEur = amountEur;
        this.rated = rated;
    }

    public Long getId() { return id; }
    public String getRecordId() { return recordId; }
    public String getImsi() { return imsi; }
    public String getMsisdn() { return msisdn; }
    public String getHomeCarrier() { return homeCarrier; }
    public String getVisitedCarrier() { return visitedCarrier; }
    public String getService() { return service; }
    public String getTs() { return ts; }
    public String getMonth() { return month; }
    public long getDurationSec() { return durationSec; }
    public long getVolumeKb() { return volumeKb; }
    public String getDestCountry() { return destCountry; }
    public double getAmountEur() { return amountEur; }
    public boolean isRated() { return rated; }
}
