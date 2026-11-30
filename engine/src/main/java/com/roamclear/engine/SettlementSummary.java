package com.roamclear.engine;

/** Aggregated settlement position for one carrier pair in one month. */
public class SettlementSummary {
    public final String homeCarrier;
    public final String visitedCarrier;
    public final String month;
    public final long records;
    public final double totalEur;
    public final long unrated;

    public SettlementSummary(String homeCarrier, String visitedCarrier, String month,
                             long records, double totalEur, long unrated) {
        this.homeCarrier = homeCarrier;
        this.visitedCarrier = visitedCarrier;
        this.month = month;
        this.records = records;
        this.totalEur = totalEur;
        this.unrated = unrated;
    }
}
