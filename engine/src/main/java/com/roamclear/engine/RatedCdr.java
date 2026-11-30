package com.roamclear.engine;

/** A CDR after tariff rating. Unrated records keep amount 0 and rated=false. */
public class RatedCdr {
    public final Cdr cdr;
    public final double amountEur;
    public final boolean rated;

    public RatedCdr(Cdr cdr, double amountEur, boolean rated) {
        this.cdr = cdr;
        this.amountEur = amountEur;
        this.rated = rated;
    }
}
