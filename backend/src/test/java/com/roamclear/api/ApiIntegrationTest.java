package com.roamclear.api;

import com.roamclear.api.repo.CdrRepository;
import com.roamclear.api.repo.DiscrepancyRepository;
import com.roamclear.api.repo.TariffRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end over H2: seed tariffs, import CDRs, rate, reconcile a statement. */
@SpringBootTest
class ApiIntegrationTest {

    @Autowired WebApplicationContext wac;
    @Autowired CdrRepository cdrs;
    @Autowired TariffRepository tariffs;
    @Autowired DiscrepancyRepository discrepancies;
    MockMvc mvc;

    static final String CDRS = String.join("\n",
            "record_id,imsi,msisdn,home_carrier,visited_carrier,service,ts,duration_sec,volume_kb,dest_country",
            "T1,imsi1,msisdn1,HCOM-IN,VCM-DE,VOICE,2026-09-01T10:00:00Z,61,0,Germany",
            "T2,imsi2,msisdn2,HCOM-IN,VCM-DE,SMS,2026-09-01T10:05:00Z,0,0,Germany",
            "T3,imsi3,msisdn3,HCOM-IN,OFR-FR,DATA,2026-09-02T11:00:00Z,0,2048,France",
            "");

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        discrepancies.deleteAll();
        cdrs.deleteAll();
    }

    @Test
    void tariffsSeededOnBoot() {
        assertEquals(9, tariffs.count(), "DataLoader seeds the sample tariff sheet");
    }

    @Test
    void importRatesAndPersists() throws Exception {
        mvc.perform(post("/api/cdrs/import").contentType("text/csv").content(CDRS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingested", is(3)))
                .andExpect(jsonPath("$.unrated", is(0)));
        mvc.perform(get("/api/cdrs"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].amountEur", is(0.28)))   // 61s voice -> 2 min * 0.14
                .andExpect(jsonPath("$[1].amountEur", is(0.03)))
                .andExpect(jsonPath("$[2].amountEur", is(0.22)));  // 2048KB -> 2MB * 0.11
    }

    @Test
    void duplicateRecordSkipped() throws Exception {
        mvc.perform(post("/api/cdrs/import").contentType("text/csv").content(CDRS));
        mvc.perform(post("/api/cdrs/import").contentType("text/csv").content(CDRS))
                .andExpect(jsonPath("$.ingested", is(0)))
                .andExpect(jsonPath("$.skippedDuplicates", is(3)));
    }

    @Test
    void settlementRollupAndReconciliation() throws Exception {
        mvc.perform(post("/api/cdrs/import").contentType("text/csv").content(CDRS));
        mvc.perform(get("/api/settlements"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].totalEur", containsInAnyOrder(0.31, 0.22)));

        String statement = "record_id,amount_eur\nT1,0.28\nT2,0.09\nT9,4.99\n";
        mvc.perform(post("/api/settlements/reconcile").contentType("text/csv").content(statement))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].type",
                        containsInAnyOrder("AMOUNT_MISMATCH", "UNKNOWN_RECORD")));
    }
}
