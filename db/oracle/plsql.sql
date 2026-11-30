-- PL/SQL settlement package: server-side rating, rollup and reconciliation.
-- Mirrors the Java engine rules (engine/src/main/java/com/roamclear/engine).

CREATE OR REPLACE PACKAGE pkg_settlement AS
    -- Rate all unrated CDRs (amount_eur = 0 AND rated = 0) using the tariff table.
    PROCEDURE rate_pending;

    -- Refresh the settlement materialized view.
    PROCEDURE refresh_summary;

    -- Reconcile rated CDRs against a partner statement staged in stg_statement
    -- (record_id, amount_eur); writes rows into discrepancies with run_id
    -- and returns it. p_tolerance_pct: allowed % difference before flagging.
    FUNCTION flag_discrepancies(p_tolerance_pct IN NUMBER DEFAULT 2.0) RETURN VARCHAR2;
END pkg_settlement;
/

CREATE OR REPLACE PACKAGE BODY pkg_settlement AS

    PROCEDURE rate_pending IS
    BEGIN
        MERGE INTO cdrs c
        USING tariffs t
        ON (t.visited_carrier = c.visited_carrier AND t.service = c.service)
        WHEN MATCHED THEN UPDATE SET
            c.amount_eur = CASE c.service
                WHEN 'VOICE' THEN CEIL(c.duration_sec / 60) * t.rate_eur
                WHEN 'SMS'   THEN t.rate_eur
                WHEN 'DATA'  THEN CEIL(c.volume_kb / 1024) * t.rate_eur
            END,
            c.rated = 1
        WHERE c.rated = 0;
    END rate_pending;

    PROCEDURE refresh_summary IS
    BEGIN
        DBMS_MVIEW.REFRESH('MV_SETTLEMENT_SUMMARY', 'C');
    END refresh_summary;

    FUNCTION flag_discrepancies(p_tolerance_pct IN NUMBER DEFAULT 2.0) RETURN VARCHAR2 IS
        v_run VARCHAR2(16) := SUBSTR(RAWTOHEX(SYS_GUID()), 1, 8);
    BEGIN
        -- partner bills a record we never ingested
        INSERT INTO discrepancies (run_id, type, record_id, expected_eur, actual_eur, note)
        SELECT v_run, 'UNKNOWN_RECORD', s.record_id, 0, s.amount_eur,
               'statement bills a record not present in the CDR feed'
        FROM   stg_statement s
        WHERE  NOT EXISTS (SELECT 1 FROM cdrs c WHERE c.record_id = s.record_id);

        -- billed amount differs from the rated amount beyond tolerance
        INSERT INTO discrepancies (run_id, type, record_id, expected_eur, actual_eur, note)
        SELECT v_run, 'AMOUNT_MISMATCH', c.record_id, c.amount_eur, s.amount_eur,
               'rated ' || c.amount_eur || ' EUR vs billed ' || s.amount_eur || ' EUR'
        FROM   stg_statement s
        JOIN   cdrs c ON c.record_id = s.record_id
        WHERE  ABS(c.amount_eur - s.amount_eur) >
               GREATEST(0.01, ABS(c.amount_eur) * p_tolerance_pct / 100);

        -- same record_id ingested more than once
        INSERT INTO discrepancies (run_id, type, record_id, expected_eur, actual_eur, note)
        SELECT v_run, 'DUPLICATE_RECORD', record_id, NULL, NULL,
               'record appears more than once in the feed'
        FROM   cdrs
        GROUP  BY record_id
        HAVING COUNT(*) > 1;

        -- records no tariff covers
        INSERT INTO discrepancies (run_id, type, record_id, expected_eur, actual_eur, note)
        SELECT v_run, 'UNRATED', record_id, 0, 0,
               'no tariff for ' || visited_carrier || '/' || service
        FROM   cdrs
        WHERE  rated = 0;

        RETURN v_run;
    END flag_discrepancies;
END pkg_settlement;
/
