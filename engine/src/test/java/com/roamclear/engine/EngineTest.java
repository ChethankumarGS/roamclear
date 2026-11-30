package com.roamclear.engine;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Rating, aggregation and reconciliation rules. */
class EngineTest {

    static Cdr cdr(String id, String vc, Cdr.Service s, long dur, long vol) {
        return new Cdr(id, "imsi", "msisdn", "HCOM-IN", vc, s, "2026-09-03T10:00:00Z", dur, vol, "Germany");
    }

    static RatingEngine engine() {
        TariffTable t = new TariffTable();
        t.put(new TariffTable.Tariff("VCM-DE", Cdr.Service.VOICE, "PER_MIN", 0.14, "2026-01-01"));
        t.put(new TariffTable.Tariff("VCM-DE", Cdr.Service.SMS, "PER_MSG", 0.03, "2026-01-01"));
        t.put(new TariffTable.Tariff("VCM-DE", Cdr.Service.DATA, "PER_MB", 0.09, "2026-01-01"));
        return new RatingEngine(t);
    }

    @Test
    void ratingRules() {
        RatingEngine eng = engine();
        assertEquals(0.28, eng.rate(cdr("a", "VCM-DE", Cdr.Service.VOICE, 61, 0)).amountEur, "voice: 61s bills 2 started minutes");
        assertEquals(0.14, eng.rate(cdr("b", "VCM-DE", Cdr.Service.VOICE, 60, 0)).amountEur, "voice: exact minute not rounded up");
        assertEquals(0.03, eng.rate(cdr("c", "VCM-DE", Cdr.Service.SMS, 0, 0)).amountEur, "sms: per message");
        assertEquals(0.18, eng.rate(cdr("d", "VCM-DE", Cdr.Service.DATA, 0, 1025)).amountEur, "data: 1025KB bills 2 started MB");
        RatedCdr unrated = eng.rate(cdr("e", "XXX-XX", Cdr.Service.VOICE, 60, 0));
        assertFalse(unrated.rated, "unknown carrier is unrated");
        assertEquals(0.0, unrated.amountEur);
    }

    @Test
    void aggregationRules() {
        List<RatedCdr> rated = engine().rateAll(Arrays.asList(
                cdr("a", "VCM-DE", Cdr.Service.VOICE, 61, 0),
                cdr("a", "VCM-DE", Cdr.Service.VOICE, 61, 0),
                cdr("b", "VCM-DE", Cdr.Service.SMS, 0, 0),
                cdr("e", "XXX-XX", Cdr.Service.VOICE, 60, 0)));
        List<SettlementSummary> sums = new SettlementAggregator().aggregate(rated);
        assertEquals(2, sums.size(), "one summary per carrier pair + month");
        assertEquals(4, sums.get(0).records + sums.get(1).records, "records kept across groups");
        assertEquals(0.59, sums.get(0).totalEur + sums.get(1).totalEur, 1e-9, "only rated amounts totalled");
        assertEquals(1, sums.get(0).unrated + sums.get(1).unrated, "unrated counted");
    }

    @Test
    void reconciliationRules() {
        List<RatedCdr> rated = engine().rateAll(Arrays.asList(
                cdr("a", "VCM-DE", Cdr.Service.VOICE, 61, 0),
                cdr("a", "VCM-DE", Cdr.Service.VOICE, 61, 0),
                cdr("b", "VCM-DE", Cdr.Service.SMS, 0, 0),
                cdr("e", "XXX-XX", Cdr.Service.VOICE, 60, 0)));
        Map<String, Double> statement = new HashMap<>();
        statement.put("a", 0.28);
        statement.put("b", 0.05);
        statement.put("ghost", 9.99);
        List<Discrepancy> d = new DiscrepancyDetector(2.0).detect(rated, statement);
        assertEquals(1, d.stream().filter(x -> x.type == Discrepancy.Type.AMOUNT_MISMATCH).count());
        assertEquals(1, d.stream().filter(x -> x.type == Discrepancy.Type.UNKNOWN_RECORD).count());
        assertEquals(1, d.stream().filter(x -> x.type == Discrepancy.Type.DUPLICATE_RECORD).count());
        assertEquals(1, d.stream().filter(x -> x.type == Discrepancy.Type.UNRATED).count());
        assertTrue(d.stream().noneMatch(x -> x.recordId.equals("a") && x.type == Discrepancy.Type.AMOUNT_MISMATCH),
                "matching amount not flagged");
    }
}
