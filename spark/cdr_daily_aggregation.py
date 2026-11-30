"""RoamClear PySpark batch job: daily per-carrier usage and revenue aggregation.

Reads a CDR CSV feed (same layout as samples/cdrs_sample.csv), joins the tariff
table, and writes one parquet rowset per (visited_carrier, service, day) with
record counts, billable units and rated EUR. Mirrors the Java engine's rating
rules so batch and online numbers reconcile.

Run locally:
    spark-submit cdr_daily_aggregation.py \
        --cdrs ../samples/cdrs_sample.csv --tariffs ../samples/tariffs.csv --out ./out_parquet
"""
import argparse

from pyspark.sql import SparkSession, functions as F
from pyspark.sql.types import DoubleType


def billable_units(service, duration_sec, volume_kb):
    """Started-minute / per-message / started-MB billing, same as RatingEngine."""
    if service == "VOICE":
        return (int(duration_sec) + 59) // 60
    if service == "SMS":
        return 1
    if service == "DATA":
        return (int(volume_kb) + 1023) // 1024
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cdrs", required=True)
    ap.add_argument("--tariffs", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()

    spark = SparkSession.builder.appName("roamclear-daily-aggregation").getOrCreate()

    cdrs = (spark.read.option("header", True).csv(args.cdrs)
            .withColumn("duration_sec", F.col("duration_sec").cast("long"))
            .withColumn("volume_kb", F.col("volume_kb").cast("long"))
            .withColumn("day", F.substring("ts", 1, 10)))
    tariffs = (spark.read.option("header", True).csv(args.tariffs)
               .withColumn("rate_eur", F.col("rate_eur").cast(DoubleType())))

    units_udf = F.udf(billable_units, "long")
    rated = (cdrs.join(F.broadcast(tariffs), ["visited_carrier", "service"], "left")
             .withColumn("units", units_udf("service", "duration_sec", "volume_kb"))
             .withColumn("amount_eur", F.when(F.col("rate_eur").isNull(), None)
                         .otherwise(F.round(F.col("units") * F.col("rate_eur"), 2))))

    daily = (rated.groupBy("visited_carrier", "service", "day")
             .agg(F.count("*").alias("records"),
                  F.sum("units").alias("billable_units"),
                  F.sum("amount_eur").alias("rated_eur"),
                  F.sum(F.when(F.col("rate_eur").isNull(), 1).otherwise(0)).alias("unrated"))
             .orderBy("day", "visited_carrier", "service"))

    daily.write.mode("overwrite").parquet(args.out)
    daily.show(30, truncate=False)
    spark.stop()


if __name__ == "__main__":
    main()
