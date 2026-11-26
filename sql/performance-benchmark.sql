\set ON_ERROR_STOP on
-- Dedicated disposable database only; dedicated benchmark table; fails if it already exists.
DO $$ BEGIN
 IF current_database() <> 'portfolio_test' OR current_user <> 'portfolio_test' THEN
  RAISE EXCEPTION 'Use the disposable portfolio_test database';
 END IF;
END $$;
CREATE TABLE portfolio_orders_benchmark (id bigint PRIMARY KEY, created_at timestamptz NOT NULL);
INSERT INTO portfolio_orders_benchmark
SELECT id, TIMESTAMPTZ '2025-01-01 00:00:00+00' + (id-1)*INTERVAL '1 minute'
FROM generate_series(1,1000000) AS id;
CREATE INDEX ON portfolio_orders_benchmark(created_at);
VACUUM ANALYZE portfolio_orders_benchmark;
SELECT count(*) AS dataset_rows FROM portfolio_orders_benchmark;
WITH a AS (SELECT * FROM portfolio_orders_benchmark WHERE (created_at AT TIME ZONE 'UTC')::date = DATE '2026-06-15'), b AS (SELECT * FROM portfolio_orders_benchmark WHERE created_at >= TIMESTAMPTZ '2026-06-15 00:00:00+00' AND created_at < TIMESTAMPTZ '2026-06-16 00:00:00+00')
SELECT (SELECT count(*) FROM a) AS original_count,
 (SELECT count(*) FROM b) AS optimized_count,
 (SELECT count(*) FROM (SELECT * FROM a EXCEPT SELECT * FROM b) d) AS missing,
 (SELECT count(*) FROM (SELECT * FROM b EXCEPT SELECT * FROM a) d) AS extra;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM portfolio_orders_benchmark WHERE (created_at AT TIME ZONE 'UTC')::date = DATE '2026-06-15';
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM portfolio_orders_benchmark WHERE created_at >= TIMESTAMPTZ '2026-06-15 00:00:00+00' AND created_at < TIMESTAMPTZ '2026-06-16 00:00:00+00';
CREATE TEMP TABLE benchmark_results(run_number int, query_type text, execution_ms numeric, shared_hit_blocks bigint, shared_read_blocks bigint);
DO $$ DECLARE i int; n text; plan json; q text; BEGIN
 FOR i IN -1..10 LOOP
  FOREACH n IN ARRAY (CASE WHEN mod(i,2)=0 THEN ARRAY['original','optimized'] ELSE ARRAY['optimized','original'] END) LOOP
   q := CASE WHEN n='original' THEN $q$SELECT * FROM portfolio_orders_benchmark WHERE (created_at AT TIME ZONE 'UTC')::date = DATE '2026-06-15'$q$ ELSE $q$SELECT * FROM portfolio_orders_benchmark WHERE created_at >= TIMESTAMPTZ '2026-06-15 00:00:00+00' AND created_at < TIMESTAMPTZ '2026-06-16 00:00:00+00'$q$ END;
   EXECUTE 'EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) ' || q INTO plan;
   IF i>0 THEN INSERT INTO benchmark_results VALUES(i,n,(plan->0->>'Execution Time')::numeric,(plan->0->'Plan'->>'Shared Hit Blocks')::bigint,(plan->0->'Plan'->>'Shared Read Blocks')::bigint); END IF;
  END LOOP;
 END LOOP;
END $$;
SELECT * FROM benchmark_results ORDER BY run_number,query_type;
SELECT query_type,count(*),min(execution_ms),max(execution_ms),avg(execution_ms),percentile_cont(0.5) WITHIN GROUP (ORDER BY execution_ms) AS median_ms,avg(shared_hit_blocks+shared_read_blocks) AS avg_buffers FROM benchmark_results GROUP BY query_type;
SELECT avg(execution_ms) FILTER (WHERE query_type='original') / NULLIF(avg(execution_ms) FILTER (WHERE query_type='optimized'),0) AS speedup FROM benchmark_results;
DROP TABLE portfolio_orders_benchmark;
