# Perfetto Trace Analysis Guide

## 🔍 SQL Queries for Perfetto UI

### 1. Count All Queries by Pattern

```sql
-- Count queries in each test scenario
SELECT 
  SUBSTR(name, 1, INSTR(name, '_User') - 1) as test_case,
  COUNT(*) as query_count,
  SUM(dur) / 1e6 as total_duration_ms,
  AVG(dur) / 1e6 as avg_duration_ms,
  MIN(dur) / 1e6 as min_duration_ms,
  MAX(dur) / 1e6 as max_duration_ms
FROM slice 
WHERE name LIKE '%Query%'
  AND name NOT LIKE '%GOOD%'
  AND name NOT LIKE '%BAD%'
GROUP BY test_case
ORDER BY query_count DESC;
```

### 2. Identify Query in Loop Patterns

```sql
-- Find sequences of queries (potential loop patterns)
WITH numbered_queries AS (
  SELECT 
    ts,
    dur,
    name,
    ROW_NUMBER() OVER (ORDER BY ts) as row_num,
    ts - LAG(ts) OVER (ORDER BY ts) as time_gap
  FROM slice
  WHERE name LIKE 'Query_User_%'
)
SELECT 
  name,
  ts / 1e6 as timestamp_ms,
  dur / 1e6 as duration_ms,
  time_gap / 1e6 as gap_from_prev_ms
FROM numbered_queries
WHERE time_gap < 10000000  -- Less than 10ms gap = likely in a loop
ORDER BY ts;
```

### 3. Compare BAD vs GOOD Patterns

```sql
-- Compare bad and good implementations
SELECT 
  CASE 
    WHEN name LIKE '%BAD%' THEN 'BAD_PATTERN'
    WHEN name LIKE '%GOOD%' THEN 'GOOD_PATTERN'
    ELSE 'OTHER'
  END as pattern_type,
  COUNT(*) as occurrence_count,
  SUM(dur) / 1e6 as total_duration_ms,
  AVG(dur) / 1e6 as avg_duration_ms
FROM slice
WHERE name LIKE '%Query%'
GROUP BY pattern_type
ORDER BY total_duration_ms DESC;
```

### 4. Find N+1 Query Problems

```sql
-- Identify potential N+1 problems by counting rapid sequential queries
WITH query_sequences AS (
  SELECT 
    ts,
    dur,
    name,
    ts - LAG(ts) OVER (ORDER BY ts) as gap,
    CASE 
      WHEN ts - LAG(ts) OVER (ORDER BY ts) < 5000000 THEN 1 
      ELSE 0 
    END as is_sequential
  FROM slice
  WHERE name LIKE '%Query_%'
)
SELECT 
  COUNT(*) as sequential_query_count,
  SUM(dur) / 1e6 as total_time_ms,
  MIN(ts) / 1e6 as start_time_ms,
  MAX(ts) / 1e6 as end_time_ms
FROM query_sequences
WHERE is_sequential = 1;
```

### 5. Track Query Counters

```sql
-- View counter values over time
SELECT 
  ts / 1e6 as timestamp_ms,
  name as counter_name,
  value as query_count
FROM counter
WHERE name LIKE '%QueryCount%'
ORDER BY ts;
```

### 6. Analyze Nested Query Patterns

```sql
-- Find nested query patterns (queries within queries)
SELECT 
  parent.name as parent_query,
  child.name as child_query,
  COUNT(*) as nesting_count,
  AVG(child.dur) / 1e6 as avg_child_duration_ms
FROM slice parent
JOIN slice child 
  ON child.ts >= parent.ts 
  AND child.ts + child.dur <= parent.ts + parent.dur
  AND child.id != parent.id
WHERE parent.name LIKE '%NestedQuery%'
  AND child.name LIKE '%Query_%'
GROUP BY parent.name, child.name;
```

### 7. Timeline of All Database Operations

```sql
-- Complete timeline of database operations
SELECT 
  ts / 1e6 as timestamp_ms,
  (ts + dur) / 1e6 as end_timestamp_ms,
  dur / 1e6 as duration_ms,
  name,
  CASE 
    WHEN name LIKE '%BAD%' THEN '🔴'
    WHEN name LIKE '%GOOD%' THEN '🟢'
    WHEN name LIKE '%Mixed%' THEN '🟡'
    ELSE '⚪'
  END as indicator
FROM slice
WHERE name LIKE '%Query%' OR name LIKE '%BAD%' OR name LIKE '%GOOD%'
ORDER BY ts;
```

### 8. Query Frequency Analysis

```sql
-- Calculate query frequency (queries per second)
WITH time_windows AS (
  SELECT 
    (ts / 1e9) as second,
    COUNT(*) as queries_in_second
  FROM slice
  WHERE name LIKE '%Query_User_%'
  GROUP BY second
)
SELECT 
  second,
  queries_in_second,
  CASE 
    WHEN queries_in_second > 10 THEN '⚠️ HIGH FREQUENCY'
    WHEN queries_in_second > 5 THEN '⚡ MODERATE'
    ELSE '✅ NORMAL'
  END as status
FROM time_windows
ORDER BY second;
```

### 9. Transaction Analysis

```sql
-- Analyze database transactions
SELECT 
  name as transaction_type,
  COUNT(*) as transaction_count,
  SUM(dur) / 1e6 as total_duration_ms,
  AVG(dur) / 1e6 as avg_duration_ms,
  MAX(dur) / 1e6 as max_duration_ms
FROM slice
WHERE name LIKE '%Insert%' 
   OR name LIKE '%Update%' 
   OR name LIKE '%Delete%'
GROUP BY name
ORDER BY total_duration_ms DESC;
```

### 10. Overall Performance Summary

```sql
-- High-level performance summary
SELECT 
  'Total Queries' as metric,
  COUNT(*) as value
FROM slice
WHERE name LIKE '%Query_%'

UNION ALL

SELECT 
  'BAD Pattern Queries' as metric,
  COUNT(*) as value
FROM slice
WHERE name LIKE '%BAD%Query%'

UNION ALL

SELECT 
  'GOOD Pattern Queries' as metric,
  COUNT(*) as value
FROM slice
WHERE name LIKE '%GOOD%Query%'

UNION ALL

SELECT 
  'Total Time (ms)' as metric,
  SUM(dur) / 1e6 as value
FROM slice
WHERE name LIKE '%Query%'

UNION ALL

SELECT 
  'Average Query Time (ms)' as metric,
  AVG(dur) / 1e6 as value
FROM slice
WHERE name LIKE '%Query_%';
```

## 📊 Visual Analysis Checklist

### In Perfetto UI:

1. **Look for these patterns:**
   - ✅ Staircase pattern = Query in Loop
   - ✅ Single thick bar = Batch Query
   - ✅ Nested boxes = Nested Queries
   - ✅ Rapid fire = High frequency queries

2. **Check Counter Tracks:**
   - QueryCount should show smooth curve for batch
   - QueryCount shows steps for loop patterns
   - Compare slopes between BAD and GOOD tests

3. **CPU Usage:**
   - BAD patterns: More CPU cycles
   - GOOD patterns: Efficient CPU usage
   - Check for thread blocking

4. **Memory Allocation:**
   - More allocations in loop patterns
   - Batch operations = fewer allocations

## 🎯 Red Flags for Query in Loop

1. **Pattern Indicators:**
   - 10+ sequential queries within 100ms
   - Identical query patterns repeated
   - Linear increase in counter values
   - Regular time gaps between queries

2. **Performance Indicators:**
   - Total time > 500ms for simple operations
   - Many small duration slices
   - High query count (>50 for simple operations)

3. **Code Smell Indicators:**
   - Query names with sequential IDs
   - Nested query sections
   - No JOIN operations visible
   - Multiple queries where 1 would suffice

## 🔧 Quick Analysis Script

Save queries as views in Perfetto:

1. Click "Show Trace Info and Metadata"
2. Go to "SQL Modules"
3. Create new module
4. Paste the queries above
5. Run and export results

## 📈 Benchmarking Results Format

Expected output format:

```
Test Case 1: Basic Query in Loop
├── Query Count: 50
├── Total Duration: 587ms
├── Avg Duration: 11.74ms
└── Pattern: N+1 (🔴 BAD)

Test Case 7: Batch Query  
├── Query Count: 1
├── Total Duration: 23ms
├── Avg Duration: 23ms
└── Pattern: Batch (🟢 GOOD)

Performance Ratio: 25.5x slower
```

## 💡 Tips for Better Analysis

1. **Use Annotations:**
   - Add custom markers in code
   - Use different counter names
   - Color-code test sections

2. **Compare Side-by-Side:**
   - Run BAD then GOOD back-to-back
   - Keep gaps between tests
   - Use consistent data sizes

3. **Multiple Runs:**
   - Run each test 3-5 times
   - Average the results
   - Account for warm-up time

4. **Export Data:**
   - Export SQL query results to CSV
   - Create charts in spreadsheet
   - Document findings

## 🚀 Advanced Detection Techniques

### Pattern Matching with Regex

```sql
-- Find all loop-like patterns using pattern matching
SELECT *
FROM slice
WHERE name REGEXP '.*Query_.*_[0-9]+$'
  AND dur < 50000000  -- < 50ms (likely single query)
ORDER BY ts;
```

### Statistical Analysis

```sql
-- Calculate standard deviation of query times
SELECT 
  AVG(dur) / 1e6 as mean_ms,
  SQRT(AVG(dur * dur) / 1e12 - (AVG(dur) / 1e6) * (AVG(dur) / 1e6)) as stddev_ms
FROM slice
WHERE name LIKE '%Query_User_%';
```

### Correlation Analysis

```sql
-- Correlate query count with duration
SELECT 
  query_count,
  total_duration_ms,
  total_duration_ms / query_count as avg_per_query_ms
FROM (
  SELECT 
    COUNT(*) as query_count,
    SUM(dur) / 1e6 as total_duration_ms
  FROM slice
  WHERE name LIKE '%Query_%'
);
```

---

**Pro Tip:** Combine these SQL queries with Perfetto's built-in metrics for comprehensive analysis!
