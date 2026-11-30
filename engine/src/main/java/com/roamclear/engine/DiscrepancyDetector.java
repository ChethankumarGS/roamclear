package com.roamclear.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reconciles rated CDRs against the visited carrier's settlement statement. */
public class DiscrepancyDetector {
    private final double tolerancePct; // e.g. 2.0 = amounts may differ by 2% or 0.01 EUR

    public DiscrepancyDetector(double tolerancePct) {
        this.tolerancePct = tolerancePct;
    }

    public List<Discrepancy> detect(List<RatedCdr> rated, Map<String, Double> statementByRecord) {
        List<Discrepancy> out = new ArrayList<>();
        Map<String, RatedCdr> byId = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (RatedCdr r : rated) {
            if (!seen.add(r.cdr.recordId)) {
                out.add(new Discrepancy(Discrepancy.Type.DUPLICATE_RECORD, r.cdr.recordId,
                        r.amountEur, r.amountEur, "record appears more than once in the feed"));
            }
            byId.putIfAbsent(r.cdr.recordId, r);
            if (!r.rated) {
                out.add(new Discrepancy(Discrepancy.Type.UNRATED, r.cdr.recordId, 0, 0,
                        "no tariff for " + r.cdr.visitedCarrier + "/" + r.cdr.service));
            }
        }
        for (Map.Entry<String, Double> e : statementByRecord.entrySet()) {
            RatedCdr r = byId.get(e.getKey());
            if (r == null) {
                out.add(new Discrepancy(Discrepancy.Type.UNKNOWN_RECORD, e.getKey(), 0, e.getValue(),
                        "statement bills a record not present in the CDR feed"));
                continue;
            }
            double expected = r.amountEur;
            double actual = e.getValue();
            double tol = Math.max(0.01, Math.abs(expected) * tolerancePct / 100.0);
            if (Math.abs(expected - actual) > tol) {
                out.add(new Discrepancy(Discrepancy.Type.AMOUNT_MISMATCH, e.getKey(), expected, actual,
                        "rated " + expected + " EUR vs billed " + actual + " EUR"));
            }
        }
        return out;
    }
}
