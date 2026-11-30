package com.roamclear.api.service;

import com.roamclear.api.model.CdrEntity;
import com.roamclear.api.model.DiscrepancyEntity;
import com.roamclear.api.repo.CdrRepository;
import com.roamclear.api.repo.DiscrepancyRepository;
import com.roamclear.engine.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Re-rates stored CDRs and reconciles them against an uploaded partner statement. */
@Service
public class ReconciliationService {
    private final CdrRepository cdrs;
    private final DiscrepancyRepository discrepancies;
    private final IngestService ingest;

    public ReconciliationService(CdrRepository cdrs, DiscrepancyRepository discrepancies, IngestService ingest) {
        this.cdrs = cdrs;
        this.discrepancies = discrepancies;
        this.ingest = ingest;
    }

    @Transactional
    public List<DiscrepancyEntity> reconcile(String statementCsv) throws IOException {
        Map<String, Double> statement = new HashMap<>();
        for (String[] c : Csv.rows(new StringReader(statementCsv))) {
            statement.put(c[0], Double.parseDouble(c[1]));
        }
        List<RatedCdr> rated = cdrs.findAll().stream().map(this::toRated).collect(Collectors.toList());
        List<Discrepancy> found = new DiscrepancyDetector(2.0).detect(rated, statement);
        String runId = UUID.randomUUID().toString().substring(0, 8);
        List<DiscrepancyEntity> rows = found.stream()
                .map(d -> new DiscrepancyEntity(runId, d.type.name(), d.recordId, d.expectedEur, d.actualEur, d.note))
                .collect(Collectors.toList());
        return discrepancies.saveAll(rows);
    }

    public List<SettlementSummary> settlements() {
        List<RatedCdr> rated = cdrs.findAll().stream().map(this::toRated).collect(Collectors.toList());
        return new SettlementAggregator().aggregate(rated);
    }

    private RatedCdr toRated(CdrEntity e) {
        Cdr c = new Cdr(e.getRecordId(), e.getImsi(), e.getMsisdn(), e.getHomeCarrier(), e.getVisitedCarrier(),
                Cdr.Service.valueOf(e.getService()), e.getTs(), e.getDurationSec(), e.getVolumeKb(), e.getDestCountry());
        return new RatedCdr(c, e.getAmountEur(), e.isRated());
    }
}
