package com.roamclear.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies interconnect tariff rules to CDRs.
 * Voice: billed per started minute. SMS: per message (one row = one message).
 * Data: per started MB.
 */
public class RatingEngine {
    private final TariffTable tariffs;

    public RatingEngine(TariffTable tariffs) {
        this.tariffs = tariffs;
    }

    public RatedCdr rate(Cdr c) {
        TariffTable.Tariff t = tariffs.find(c.visitedCarrier, c.service);
        if (t == null) return new RatedCdr(c, 0.0, false);
        double amount;
        switch (c.service) {
            case VOICE: amount = ((c.durationSec + 59) / 60) * t.rateEur; break;
            case SMS:   amount = t.rateEur; break;
            case DATA:  amount = ((c.volumeKb + 1023) / 1024) * t.rateEur; break;
            default:    return new RatedCdr(c, 0.0, false);
        }
        return new RatedCdr(c, Math.round(amount * 100.0) / 100.0, true);
    }

    public List<RatedCdr> rateAll(List<Cdr> cdrs) {
        List<RatedCdr> out = new ArrayList<>(cdrs.size());
        for (Cdr c : cdrs) out.add(rate(c));
        return out;
    }
}
