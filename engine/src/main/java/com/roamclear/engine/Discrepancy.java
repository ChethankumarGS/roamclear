package com.roamclear.engine;

/** One billing discrepancy found while reconciling rated CDRs with the partner's statement. */
public class Discrepancy {
    public enum Type {
        AMOUNT_MISMATCH,   // statement amount differs from rated amount beyond tolerance
        UNKNOWN_RECORD,    // statement bills a record_id we never received
        DUPLICATE_RECORD,  // same record_id present more than once in the feed
        UNRATED            // no tariff on file for the carrier+service
    }

    public final Type type;
    public final String recordId;
    public final double expectedEur;
    public final double actualEur;
    public final String note;

    public Discrepancy(Type type, String recordId, double expectedEur, double actualEur, String note) {
        this.type = type;
        this.recordId = recordId;
        this.expectedEur = expectedEur;
        this.actualEur = actualEur;
        this.note = note;
    }
}
