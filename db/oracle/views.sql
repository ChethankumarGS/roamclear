-- Settlement rollup views. Oracle materialized view for the hot path
-- (queried by the portal after every reconciliation run).

CREATE OR REPLACE VIEW v_settlement_summary AS
SELECT home_carrier,
       visited_carrier,
       settlement_month,
       COUNT(*)               AS records,
       SUM(amount_eur)        AS total_eur,
       SUM(CASE WHEN rated = 0 THEN 1 ELSE 0 END) AS unrated
FROM   cdrs
GROUP  BY home_carrier, visited_carrier, settlement_month;

CREATE MATERIALIZED VIEW mv_settlement_summary
BUILD IMMEDIATE
REFRESH COMPLETE ON DEMAND
AS
SELECT home_carrier,
       visited_carrier,
       settlement_month,
       COUNT(*)               AS records,
       SUM(amount_eur)        AS total_eur,
       SUM(CASE WHEN rated = 0 THEN 1 ELSE 0 END) AS unrated
FROM   cdrs
GROUP  BY home_carrier, visited_carrier, settlement_month;

-- B-tree index on the materialized view's rollup key.
CREATE INDEX idx_mv_settle_key ON mv_settlement_summary (visited_carrier, settlement_month);
