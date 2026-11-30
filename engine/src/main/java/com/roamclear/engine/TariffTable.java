package com.roamclear.engine;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** Inter-operator tariff (IOT) rates per visited carrier and service, in EUR. */
public class TariffTable {
    public static class Tariff {
        public final String visitedCarrier;
        public final Cdr.Service service;
        public final String unit;       // PER_MIN | PER_MSG | PER_MB
        public final double rateEur;
        public final String effectiveFrom;

        public Tariff(String visitedCarrier, Cdr.Service service, String unit, double rateEur, String effectiveFrom) {
            this.visitedCarrier = visitedCarrier;
            this.service = service;
            this.unit = unit;
            this.rateEur = rateEur;
            this.effectiveFrom = effectiveFrom;
        }
    }

    private final Map<String, Tariff> byCarrierService = new HashMap<>();

    public void put(Tariff t) {
        byCarrierService.put(t.visitedCarrier + "|" + t.service, t);
    }

    public Tariff find(String visitedCarrier, Cdr.Service service) {
        return byCarrierService.get(visitedCarrier + "|" + service);
    }

    public static TariffTable load(Reader r) throws IOException {
        TariffTable t = new TariffTable();
        for (String[] c : Csv.rows(r)) {
            t.put(new Tariff(c[0], Cdr.Service.valueOf(c[1]), c[2], Double.parseDouble(c[3]), c[4]));
        }
        return t;
    }
}
