# ✅ Implementation Checklist

## Phase 1: Setup (10 phút)

### □ Step 1: Giải nén project
```bash
tar -xzf QueryInLoopTestApp.tar.gz
cd QueryInLoopTestApp
```
**Verify:** Folder structure có đầy đủ files

---

### □ Step 2: Kiểm tra dependencies
```bash
# Check Android Studio
which studio

# Check adb
adb version

# Check Java
java -version  # Should be 17+
```
**Verify:** Tất cả tools đã cài đặt

---

### □ Step 3: Connect device
```bash
# Enable USB debugging trên điện thoại
# Settings → Developer Options → USB Debugging

# Check connection
adb devices
```
**Verify:** Device hiển thị trong list

---

### □ Step 4: Build project
```bash
chmod +x gradlew
./gradlew clean
./gradlew assembleDebug
```
**Verify:** APK được tạo tại `app/build/outputs/apk/debug/app-debug.apk`

---

### □ Step 5: Install app
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```
**Verify:** App "Query Loop Test" xuất hiện trên device

---

## Phase 2: Test App (5 phút)

### □ Step 6: Launch app
```bash
adb shell am start -n com.example.queryinlooptest/.MainActivity
```
**Verify:** App mở và hiển thị UI

---

### □ Step 7: Seed database
- Tap "0. Seed Database"
- Wait for "✅ Database seeded successfully"
**Verify:** Status text hiển thị 100 users, 50 products, etc.

---

### □ Step 8: Test một case
- Tap "1. Basic Query in Loop (BAD)"
- Wait for completion message
- Check duration displayed
**Verify:** Duration ~500-800ms, "Completed" message xuất hiện

---

## Phase 3: Capture Trace (5 phút)

### □ Step 9: Start Perfetto recording

**Option A: Automated**
```bash
chmod +x capture_trace.sh
./capture_trace.sh
# Choose option 4 (Quick capture)
```

**Option B: Manual**
```bash
adb shell perfetto \
  -o /data/misc/perfetto-traces/trace \
  -t 30s \
  sched freq idle database
```
**Verify:** Recording started message

---

### □ Step 10: Run test sequence
Trong 30 giây, run các tests theo thứ tự:
1. ☑️ Basic Query in Loop (BAD)
2. ☑️ Batch Query (GOOD)
3. ☑️ Nested Query in Loop (BAD)
4. ☑️ JOIN Query (GOOD)
5. ☑️ Complex Query in Loop (BAD)

**Verify:** Mỗi test hoàn thành với duration message

---

### □ Step 11: Pull trace file
```bash
# If using manual method
adb pull /data/misc/perfetto-traces/trace my_trace_$(date +%Y%m%d_%H%M%S).perfetto
```
**Verify:** File exists và > 0 bytes

---

## Phase 4: Analyze (10 phút)

### □ Step 12: Open Perfetto UI
```bash
# Browser
open https://ui.perfetto.dev
# Or
xdg-open https://ui.perfetto.dev
```
**Verify:** Perfetto UI loads

---

### □ Step 13: Load trace
- Drag and drop trace file vào Perfetto UI
- Wait for parsing (10-30 seconds)
**Verify:** Timeline appears với slices

---

### □ Step 14: Find query patterns
- Tìm section "BAD_QueryInLoop_Basic"
- Zoom vào để xem individual queries
- Count số lượng `Query_User_*` slices
**Verify:** Thấy 50 consecutive query slices

---

### □ Step 15: Compare with batch query
- Tìm section "GOOD_BatchQuery"
- So sánh duration và số queries
**Verify:** 
- BAD: 50 queries, ~600ms
- GOOD: 1 query, ~25ms

---

### □ Step 16: Run SQL analysis
- Click "Show Trace Info and Metadata"
- Go to "SQL Modules"
- Paste query from ANALYSIS_GUIDE.md:
```sql
SELECT name, COUNT(*) as query_count
FROM slice 
WHERE name LIKE '%Query_User_%'
GROUP BY name
ORDER BY query_count DESC;
```
**Verify:** Results show query counts

---

## Phase 5: Verification (5 phút)

### □ Step 17: Check counter tracks
- Look for "QueryCount" counter in timeline
- Verify it increments 50 times for BAD pattern
- Verify it increments 1 time for GOOD pattern
**Verify:** Counter behavior matches expectations

---

### □ Step 18: Measure durations
For each test case, note:
- Number of queries
- Total duration
- Pattern type

| Test | Queries | Duration | Status |
|------|---------|----------|--------|
| BAD #1 | _____ | _____ms | ☐ |
| GOOD #7 | _____ | _____ms | ☐ |
| BAD #2 | _____ | _____ms | ☐ |
| GOOD #8 | _____ | _____ms | ☐ |

**Verify:** BAD tests 10-25x slower than GOOD tests

---

### □ Step 19: Export data
```sql
-- In Perfetto UI SQL
SELECT 
  name,
  dur/1e6 as duration_ms,
  ts/1e6 as timestamp_ms
FROM slice
WHERE name LIKE '%Query%'
ORDER BY ts;
```
- Copy results
- Save to CSV
**Verify:** Data exported successfully

---

### □ Step 20: Document findings
Create summary:
```
Test Results:
- BAD Pattern: 50 queries, 600ms
- GOOD Pattern: 1 query, 25ms
- Performance Ratio: 24x faster
- Visual Pattern: Staircase vs Single Bar
```
**Verify:** Documentation complete

---

## Phase 6: Advanced Testing (Optional - 15 phút)

### □ Step 21: Run all test cases
Execute all 12 tests systematically
**Verify:** All tests complete successfully

---

### □ Step 22: Multiple trace captures
Capture 3 separate traces:
1. Only BAD patterns (1-6)
2. Only GOOD patterns (7-10)
3. Mixed pattern (11)
**Verify:** 3 distinct trace files

---

### □ Step 23: Statistical analysis
Calculate for each pattern:
- Mean duration
- Std deviation
- Min/max values
**Verify:** Consistent results across runs

---

### □ Step 24: Create comparison chart
Plot results:
- X-axis: Test case number
- Y-axis: Duration (ms)
- Colors: Red (BAD), Green (GOOD)
**Verify:** Clear visual difference

---

## Troubleshooting Checklist

### If build fails:
- ☐ Check Java version (need 17+)
- ☐ Check Android SDK installed
- ☐ Clean build: `./gradlew clean`
- ☐ Invalidate caches in Android Studio

### If app crashes:
- ☐ Check logcat: `adb logcat | grep QueryInLoop`
- ☐ Clear app data: `adb shell pm clear com.example.queryinlooptest`
- ☐ Reinstall app
- ☐ Check device storage

### If no trace data:
- ☐ Try with root: `adb root`
- ☐ Check permissions: `adb shell ls -la /data/misc/perfetto-traces/`
- ☐ Verify recording started
- ☐ Check device supports Perfetto

### If Perfetto UI issues:
- ☐ Check trace file size > 0
- ☐ Try different browser
- ☐ Clear browser cache
- ☐ Use local Perfetto instead of ui.perfetto.dev

---

## Success Criteria

You have successfully completed when:

✅ App builds and runs
✅ Database seeded with 350+ records
✅ All 12 test cases execute
✅ Perfetto trace captured
✅ Trace loads in Perfetto UI
✅ Can see query patterns in timeline
✅ Can run SQL queries on trace
✅ BAD patterns show 10-25x slower
✅ Documentation complete
✅ Data ready for analysis

---

## Time Breakdown

| Phase | Time | Status |
|-------|------|--------|
| Setup | 10 min | ☐ |
| Test App | 5 min | ☐ |
| Capture Trace | 5 min | ☐ |
| Analyze | 10 min | ☐ |
| Verification | 5 min | ☐ |
| **Total** | **35 min** | |

---

## Final Deliverables Checklist

After completion, you should have:

- ☐ Working Android app installed on device
- ☐ Database with test data (100 users, 50 products, etc.)
- ☐ At least 1 Perfetto trace file
- ☐ Screenshots of timeline showing patterns
- ☐ SQL query results exported to CSV
- ☐ Performance measurements documented
- ☐ Comparison data (BAD vs GOOD)
- ☐ Understanding of query patterns

---

## Next Steps After Completion

1. ☐ Use trace data to train detection model
2. ☐ Create automated test suite
3. ☐ Build checker tool
4. ☐ Add more test scenarios
5. ☐ Integrate with CI/CD
6. ☐ Share findings with team

---

**Pro Tip:** Print this checklist và tick off items as you complete them! ✨
