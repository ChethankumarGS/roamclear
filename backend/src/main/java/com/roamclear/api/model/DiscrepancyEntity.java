package com.roamclear.api.model;

import javax.persistence.*;

/** One flagged billing discrepancy from a statement reconciliation run. */
@Entity
@Table(name = "discrepancies", indexes = @Index(name = "idx_disc_run", columnList = "runId"))
public class DiscrepancyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String runId;
    @Column(nullable = false)
    private String type;          // AMOUNT_MISMATCH | UNKNOWN_RECORD | DUPLICATE_RECORD | UNRATED
    @Column(nullable = false)
    private String recordId;
    private double expectedEur;
    private double actualEur;
    @Column(length = 512)
    private String note;

    protected DiscrepancyEntity() {}

    public DiscrepancyEntity(String runId, String type, String recordId,
                             double expectedEur, double actualEur, String note) {
        this.runId = runId;
        this.type = type;
        this.recordId = recordId;
        this.expectedEur = expectedEur;
        this.actualEur = actualEur;
        this.note = note;
    }

    public Long getId() { return id; }
    public String getRunId() { return runId; }
    public String getType() { return type; }
    public String getRecordId() { return recordId; }
    public double getExpectedEur() { return expectedEur; }
    public double getActualEur() { return actualEur; }
    public String getNote() { return note; }
}
