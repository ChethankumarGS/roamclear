package com.roamclear.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Rolls rated CDRs up into per-carrier-pair, per-month settlement positions. */
public class SettlementAggregator {

    public List<SettlementSummary> aggregate(List<RatedCdr> rated) {
        Map<String, long[]> counts = new TreeMap<>();
        Map<String, Double> totals = new TreeMap<>();
        for (RatedCdr r : rated) {
            String key = r.cdr.homeCarrier + "|" + r.cdr.visitedCarrier + "|" + r.cdr.month();
            long[] c = counts.computeIfAbsent(key, k -> new long[2]);
            c[0]++;
            if (!r.rated) c[1]++;
            totals.merge(key, r.amountEur, Double::sum);
        }
        List<SettlementSummary> out = new ArrayList<>();
        for (Map.Entry<String, long[]> e : counts.entrySet()) {
            String[] k = e.getKey().split("\\|");
            double total = Math.round(totals.get(e.getKey()) * 100.0) / 100.0;
            out.add(new SettlementSummary(k[0], k[1], k[2], e.getValue()[0], total, e.getValue()[1]));
        }
        return out;
    }
}
