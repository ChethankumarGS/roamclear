package com.roamclear.api.web;

import com.roamclear.api.model.CdrEntity;
import com.roamclear.api.model.DiscrepancyEntity;
import com.roamclear.api.model.TariffEntity;
import com.roamclear.api.repo.CdrRepository;
import com.roamclear.api.repo.DiscrepancyRepository;
import com.roamclear.api.repo.TariffRepository;
import com.roamclear.api.service.IngestService;
import com.roamclear.api.service.ReconciliationService;
import com.roamclear.engine.SettlementSummary;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin // the analytics portal is served from a different origin in the demo deploy
public class ApiController {
    private final CdrRepository cdrs;
    private final TariffRepository tariffs;
    private final DiscrepancyRepository discrepancies;
    private final IngestService ingest;
    private final ReconciliationService reconciliation;

    public ApiController(CdrRepository cdrs, TariffRepository tariffs, DiscrepancyRepository discrepancies,
                         IngestService ingest, ReconciliationService reconciliation) {
        this.cdrs = cdrs;
        this.tariffs = tariffs;
        this.discrepancies = discrepancies;
        this.ingest = ingest;
        this.reconciliation = reconciliation;
    }

    @PostMapping(value = "/cdrs/import", consumes = "text/csv")
    public IngestService.IngestResult importCdrs(@RequestBody String csv) throws IOException {
        return ingest.importCsv(csv);
    }

    @GetMapping("/cdrs")
    public List<CdrEntity> cdrs() {
        return cdrs.findAll();
    }

    @GetMapping("/tariffs")
    public List<TariffEntity> tariffs() {
        return tariffs.findAll();
    }

    @GetMapping("/settlements")
    public List<SettlementSummary> settlements() {
        return reconciliation.settlements();
    }

    @PostMapping(value = "/settlements/reconcile", consumes = "text/csv", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<DiscrepancyEntity> reconcile(@RequestBody String statementCsv) throws IOException {
        return reconciliation.reconcile(statementCsv);
    }

    @GetMapping("/discrepancies")
    public List<DiscrepancyEntity> discrepancies() {
        return discrepancies.findAll();
    }
}
