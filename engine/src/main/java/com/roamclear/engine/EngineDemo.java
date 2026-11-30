package com.roamclear.engine;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * End-to-end demo: ingest the bundled sample feed, rate it, reconcile against the
 * sample statement, print the settlement position, and write JSON snapshots for the
 * analytics portal's demo mode (frontend/public/demo/*.json).
 */
public class EngineDemo {
    public static void main(String[] args) throws IOException {
        Path root = Paths.get(args.length > 0 ? args[0] : "../..").normalize();
        List<Cdr> cdrs = Csv.cdrs(new FileReader(root.resolve("samples/cdrs_sample.csv").toFile()));
        TariffTable tariffs = TariffTable.load(new FileReader(root.resolve("samples/tariffs.csv").toFile()));
        Map<String, Double> statement = new HashMap<>();
        for (String[] c : Csv.rows(new FileReader(root.resolve("samples/statement_sample.csv").toFile()))) {
            statement.put(c[0], Double.parseDouble(c[1]));
        }

        RatingEngine rating = new RatingEngine(tariffs);
        List<RatedCdr> rated = rating.rateAll(cdrs);
        List<SettlementSummary> summaries = new SettlementAggregator().aggregate(rated);
        List<Discrepancy> discrepancies = new DiscrepancyDetector(2.0).detect(rated, statement);

        System.out.println("carrier pair        month     records  unrated   total EUR");
        for (SettlementSummary s : summaries) {
            System.out.printf("%-19s %-9s %7d  %7d  %10.2f%n",
                    s.homeCarrier + "->" + s.visitedCarrier, s.month, s.records, s.unrated, s.totalEur);
        }
        System.out.println("\ndiscrepancies: " + discrepancies.size());
        for (Discrepancy d : discrepancies) {
            System.out.printf("  %-16s %-9s expected=%8.2f actual=%8.2f  %s%n",
                    d.type, d.recordId, d.expectedEur, d.actualEur, d.note);
        }

        Path demo = root.resolve("frontend/public/demo");
        Files.createDirectories(demo);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < summaries.size(); i++) {
            SettlementSummary s = summaries.get(i);
            if (i > 0) sb.append(',');
            sb.append(Json.obj("homeCarrier", Json.esc(s.homeCarrier), "visitedCarrier", Json.esc(s.visitedCarrier),
                    "month", Json.esc(s.month), "records", String.valueOf(s.records),
                    "totalEur", Json.num(s.totalEur), "unrated", String.valueOf(s.unrated)));
        }
        Files.write(demo.resolve("summary.json"), sb.append(']').toString().getBytes("UTF-8"));

        sb = new StringBuilder("[");
        for (int i = 0; i < discrepancies.size(); i++) {
            Discrepancy d = discrepancies.get(i);
            if (i > 0) sb.append(',');
            sb.append(Json.obj("type", Json.esc(d.type.name()), "recordId", Json.esc(d.recordId),
                    "expectedEur", Json.num(d.expectedEur), "actualEur", Json.num(d.actualEur),
                    "note", Json.esc(d.note)));
        }
        Files.write(demo.resolve("discrepancies.json"), sb.append(']').toString().getBytes("UTF-8"));

        sb = new StringBuilder("[");
        for (int i = 0; i < rated.size(); i++) {
            RatedCdr r = rated.get(i);
            if (i > 0) sb.append(',');
            sb.append(Json.obj("recordId", Json.esc(r.cdr.recordId), "visitedCarrier", Json.esc(r.cdr.visitedCarrier),
                    "service", Json.esc(r.cdr.service.name()), "ts", Json.esc(r.cdr.timestamp),
                    "durationSec", String.valueOf(r.cdr.durationSec), "volumeKb", String.valueOf(r.cdr.volumeKb),
                    "amountEur", Json.num(r.amountEur), "rated", String.valueOf(r.rated)));
        }
        Files.write(demo.resolve("cdrs.json"), sb.append(']').toString().getBytes("UTF-8"));
        System.out.println("\nwrote demo snapshots to " + demo);
    }
}
