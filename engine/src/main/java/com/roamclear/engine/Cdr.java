package com.roamclear.engine;

/** One Call Detail Record (CDR) as ingested from a TAP/CSV feed. */
public class Cdr {
    public enum Service { VOICE, SMS, DATA }

    public final String recordId;
    public final String imsi;
    public final String msisdn;
    public final String homeCarrier;
    public final String visitedCarrier;
    public final Service service;
    public final String timestamp;      // ISO-8601, kept as string: grouping is by yyyy-MM
    public final long durationSec;
    public final long volumeKb;
    public final String destCountry;

    public Cdr(String recordId, String imsi, String msisdn, String homeCarrier, String visitedCarrier,
               Service service, String timestamp, long durationSec, long volumeKb, String destCountry) {
        this.recordId = recordId;
        this.imsi = imsi;
        this.msisdn = msisdn;
        this.homeCarrier = homeCarrier;
        this.visitedCarrier = visitedCarrier;
        this.service = service;
        this.timestamp = timestamp;
        this.durationSec = durationSec;
        this.volumeKb = volumeKb;
        this.destCountry = destCountry;
    }

    public String month() {
        return timestamp.substring(0, 7); // yyyy-MM
    }
}
