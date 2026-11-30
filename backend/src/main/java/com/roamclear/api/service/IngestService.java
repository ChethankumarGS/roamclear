package com.roamclear.api.service;

import com.roamclear.api.model.CdrEntity;
import com.roamclear.api.model.TariffEntity;
import com.roamclear.api.repo.CdrRepository;
import com.roamclear.api.repo.TariffRepository;
import com.roamclear.engine.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/** Parses a CDR CSV feed, rates each record with the engine's tariff rules and stores it. */
@Service
public class IngestService {
    private final CdrRepository cdrs;
    private final TariffRepository tariffs;

    public IngestService(CdrRepository cdrs, TariffRepository tariffs) {
        this.cdrs = cdrs;
        this.tariffs = tariffs;
    }

    /** Import outcome counts. */
    public static class IngestResult {
        private final int ingested;
        private final int skippedDuplicates;
        private final long unrated;

        public IngestResult(int ingested, int skippedDuplicates, long unrated) {
            this.ingested = ingested;
            this.skippedDuplicates = skippedDuplicates;
            this.unrated = unrated;
        }

        public int getIngested() { return ingested; }
        public int getSkippedDuplicates() { return skippedDuplicates; }
        public long getUnrated() { return unrated; }
    }

    @Transactional
    public IngestResult importCsv(String csvBody) throws IOException {
        RatingEngine rating = new RatingEngine(currentTariffTable());
        int ingested = 0;
        int skipped = 0;
        long unrated = 0;
        List<CdrEntity> batch = new ArrayList<>();
        for (Cdr c : Csv.cdrs(new StringReader(csvBody))) {
            if (cdrs.existsByRecordId(c.recordId)) {
                skipped++;
                continue;
            }
            RatedCdr r = rating.rate(c);
            if (!r.rated) unrated++;
            batch.add(new CdrEntity(c.recordId, c.imsi, c.msisdn, c.homeCarrier, c.visitedCarrier,
                    c.service.name(), c.timestamp, c.month(), c.durationSec, c.volumeKb, c.destCountry,
                    r.amountEur, r.rated));
            ingested++;
        }
        cdrs.saveAll(batch);
        return new IngestResult(ingested, skipped, unrated);
    }

    public TariffTable currentTariffTable() {
        TariffTable t = new TariffTable();
        for (TariffEntity e : tariffs.findAll()) {
            t.put(new TariffTable.Tariff(e.getVisitedCarrier(), Cdr.Service.valueOf(e.getService()),
                    e.getUnit(), e.getRateEur(), e.getEffectiveFrom()));
        }
        return t;
    }
}
