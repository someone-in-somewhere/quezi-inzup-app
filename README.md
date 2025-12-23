# Query-in-Loop Test App

Ứng dụng Android để tạo test cases và traces cho việc phát hiện anti-pattern **Query in Loop** bằng Perfetto UI.

## 📋 Mục đích

App này được thiết kế để:
- Tạo ra nhiều patterns khác nhau của database queries (cả tốt và xấu)
- Tích hợp Perfetto tracing để capture performance data
- Phục vụ làm testcase cho checker phát hiện query-in-loop patterns
- Giúp phân tích và so sánh performance giữa các approaches

## 🏗️ Kiến trúc

### Database Schema
```
Users (100 records)
├── id, name, email, age
└── departmentId → Departments

Departments (5 records)
├── id, name, budget

Products (50 records)
├── id, name, price
└── categoryId → Categories

Categories (5 records)
├── id, name

Orders (200 records)
├── id, userId → Users
├── productId → Products
└── quantity, totalPrice
```

### Test Cases

#### 🔴 BAD PATTERNS (Anti-patterns)

1. **Basic Query in Loop** - N+1 Problem
   - Lấy 50 users bằng 50 queries riêng biệt
   - Pattern: `for (id in ids) { query(id) }`

2. **Nested Query in Loop** - Double N+1
   - Lấy user và department của mỗi user
   - 30 users × 2 queries = 60 queries

3. **Complex Query in Loop** - Triple Nested
   - User → Orders → Products
   - Cascade query trong nhiều levels

4. **Aggregation Query in Loop**
   - Count users cho từng department trong loop
   - Thay vì dùng GROUP BY

5. **Update Query in Loop**
   - Update từng record một
   - Thay vì batch update

6. **Sync Query in Loop** - WORST!
   - Blocking queries trên IO thread
   - Giả lập worst-case scenario

#### 🟢 GOOD PATTERNS (Optimized)

7. **Batch Query**
   - Single query với `WHERE IN`
   - 50 users trong 1 query

8. **JOIN Query**
   - Sử dụng SQL JOIN thay vì multiple queries
   - Efficient relationship queries

9. **Batch Update**
   - Update nhiều records trong 1 transaction
   - Sử dụng Room's bulk operations

10. **Batch Insert**
    - Insert 100 records cùng lúc
    - Single transaction

#### 🟡 MIXED PATTERNS

11. **Mixed Patterns**
    - Kết hợp bad và good patterns
    - Để so sánh trực tiếp performance

## 🚀 Cách sử dụng

### 1. Build và Install

> 💡 **Cài đặt trên điện thoại?** Xem hướng dẫn chi tiết tại [MOBILE_INSTALL.md](MOBILE_INSTALL.md)

```bash
# Clone hoặc copy project
cd QueryInLoopTestApp

# Build APK
./gradlew assembleDebug

# Install vào device
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 2. Chạy App

1. Mở app "Query Loop Test"
2. Ấn "0. Seed Database" để khởi tạo dữ liệu
3. Chờ message "Database seeded successfully"

### 3. Capture Perfetto Trace

#### Option 1: Sử dụng Perfetto Command Line

```bash
# Start recording
adb shell perfetto \
  -c - --txt \
  -o /data/misc/perfetto-traces/trace \
  <<EOF
buffers: {
    size_kb: 63488
    fill_policy: DISCARD
}

buffers: {
    size_kb: 2048
    fill_policy: DISCARD
}

data_sources: {
    config {
        name: "linux.ftrace"
        ftrace_config {
            ftrace_events: "sched/sched_switch"
            ftrace_events: "power/suspend_resume"
            ftrace_events: "sched/sched_wakeup"
            ftrace_events: "sched/sched_wakeup_new"
            ftrace_events: "sched/sched_waking"
            ftrace_events: "sched/sched_process_exit"
            ftrace_events: "sched/sched_process_free"
            ftrace_events: "task/task_newtask"
            ftrace_events: "task/task_rename"
            atrace_categories: "dalvik"
            atrace_categories: "database"
            atrace_categories: "view"
            atrace_apps: "com.example.queryinlooptest"
        }
    }
}

data_sources: {
    config {
        name: "linux.process_stats"
        target_buffer: 1
        process_stats_config {
            scan_all_processes_on_start: true
        }
    }
}

duration_ms: 30000
EOF
```

Hoặc đơn giản hơn:

```bash
# Record 30 seconds
adb shell perfetto \
  -o /data/misc/perfetto-traces/trace \
  -t 30s \
  sched freq idle am wm gfx view binder_driver hal dalvik camera input res memory database
```

#### Option 2: Sử dụng Android Studio Profiler

1. Mở Android Studio
2. View → Tool Windows → Profiler
3. Select app process
4. Click "+" → Start recording → Custom
5. Enable: Database, System Trace
6. Chạy test cases
7. Stop recording

#### Option 3: Sử dụng Systrace (deprecated nhưng vẫn hoạt động)

```bash
# Record 30 seconds
python $ANDROID_HOME/platform-tools/systrace/systrace.py \
  --time=30 \
  -o trace.html \
  -a com.example.queryinlooptest \
  dalvik database view sched freq
```

### 4. Chạy Test Cases

Trong khi recording:

1. Ấn các test cases theo thứ tự (hoặc random)
2. Chờ mỗi test hoàn thành (hiển thị duration)
3. Có thể chạy multiple tests trong 1 trace session

**Recommended test sequence:**
```
1. Seed Database
2. Basic Query in Loop (BAD)
3. Batch Query (GOOD)
4. Nested Query in Loop (BAD)
5. JOIN Query (GOOD)
6. Complex Query in Loop (BAD)
...
```

### 5. Stop Recording và Pull Trace

```bash
# Nếu dùng perfetto command line
# Đợi 30s hoặc Ctrl+C để stop

# Pull trace file
adb pull /data/misc/perfetto-traces/trace ./trace.perfetto

# Nếu dùng systrace
# File trace.html đã có sẵn
```

### 6. Phân tích với Perfetto UI

```bash
# Mở browser
# Vào: https://ui.perfetto.dev

# Hoặc local
python -m http.server 8000
# Mở: http://localhost:8000/ui.perfetto.dev
```

**Load trace file:**
1. Click "Open trace file"
2. Select `trace.perfetto` hoặc kéo thả vào UI
3. Đợi parse hoàn thành

## 🔍 Cách phân tích Query in Loop trong Perfetto

### Các dấu hiệu để tìm

1. **Pattern Recognition:**
   - Tìm sections có prefix `BAD_QueryInLoop_*`
   - Tìm nhiều traces liên tiếp với pattern `Query_User_*`
   - So sánh với `GOOD_BatchQuery` sections

2. **Query Count Counter:**
   - Mỗi test case có counter tên `QueryCount`, `NestedQueryCount`, etc.
   - Counter này increment sau mỗi query
   - Track counter values để đếm số queries

3. **Timeline Patterns:**
   - Query in Loop: Nhiều bars ngắn liên tiếp (staircase pattern)
   - Batch Query: 1 bar dài
   - Nested: Multiple layers của staircase

4. **Duration Comparison:**
   ```
   BAD:  |_|_|_|_|_|_|_|_|_|_|  (50 small queries)
   GOOD: |_____________________|  (1 big query)
   ```

### Key Metrics

1. **Total Duration:**
   - BAD: ~500-1000ms cho 50 queries
   - GOOD: ~20-50ms cho 1 batch query

2. **Query Count:**
   - BAD Case 1: 50 queries
   - BAD Case 2: 60 queries (nested)
   - BAD Case 3: 100+ queries (complex)
   - GOOD: 1 query

3. **CPU Time:**
   - Query in loop tốn nhiều CPU time hơn
   - Context switches nhiều hơn

### Perfetto UI Features to Use

1. **SQL Query View:**
   ```sql
   SELECT 
     ts, 
     dur, 
     name 
   FROM slice 
   WHERE name LIKE '%Query%' 
   ORDER BY ts;
   ```

2. **Counter Tracks:**
   - Xem graph của QueryCount counter
   - Slope steep = nhiều queries nhanh

3. **Aggregation:**
   - Group by slice name
   - Count occurrences
   - Sum duration

## 📊 Expected Results

### Test Case 1: Basic Query in Loop (BAD)
```
Queries: 50
Duration: ~500-800ms
Pattern: Linear increase in counter
Trace: 50 separate "Query_User_*" slices
```

### Test Case 7: Batch Query (GOOD)
```
Queries: 1
Duration: ~20-50ms
Pattern: Single counter increment
Trace: 1 "Single_Batch_Query" slice
```

### Ratio: BAD vs GOOD ≈ 10-20x slower

## 🛠️ Troubleshooting

### Không có trace data
```bash
# Check permissions
adb shell ls -la /data/misc/perfetto-traces/

# Try with su
adb root
adb shell perfetto ...
```

### App crash khi chạy test
```bash
# Check logcat
adb logcat -s QueryInLoopTest:* AndroidRuntime:E

# Clear app data
adb shell pm clear com.example.queryinlooptest
```

### Trace file quá lớn
```bash
# Reduce buffer size trong config
buffers: {
    size_kb: 8192  # Smaller buffer
    ...
}

# Hoặc shorter duration
duration_ms: 10000  # 10 seconds instead of 30
```

### Không thấy app traces
```bash
# Enable debug mode
adb shell setprop debug.atrace.tags.enableflags 0x1000

# Restart app
adb shell am force-stop com.example.queryinlooptest
```

## 📱 Requirements

- Android 8.0+ (API 26+)
- ADB installed and configured
- Device with developer options enabled
- ~50MB storage for traces

## 🔧 Customization

### Thêm test case mới

Edit `scenarios/QueryTestScenarios.kt`:

```kotlin
suspend fun testYourNewPattern() = withContext(Dispatchers.IO) {
    TracingHelper.traceSection("YOUR_PATTERN_NAME") {
        // Your query logic here
        var queryCount = 0
        
        for (...) {
            // Do queries
            queryCount++
            TracingHelper.setCounter("YourCounter", queryCount)
        }
    }
}
```

Add to `MainActivity.kt`:

```kotlin
TestCase("N. Your Test", "Description") {
    scenarios.testYourNewPattern()
}
```

### Modify database schema

Edit entities in `data/` folder và update DAO queries.

### Change trace markers

Edit `tracing/TracingHelper.kt` để customize trace names và counters.

## 📖 Related Documentation

### Project Documentation
- 📱 [MOBILE_INSTALL.md](MOBILE_INSTALL.md) - Hướng dẫn cài đặt trên điện thoại
- 🚀 [QUICKSTART.md](QUICKSTART.md) - Quick start guide
- 📊 [ANALYSIS_GUIDE.md](ANALYSIS_GUIDE.md) - Perfetto analysis guide
- 📋 [CHECKLIST.md](CHECKLIST.md) - Testing checklist
- 🎯 [TEST_SCENARIOS.md](TEST_SCENARIOS.md) - Detailed test scenarios

### External Resources
- [Perfetto Documentation](https://perfetto.dev/docs/)
- [Android Tracing](https://developer.android.com/topic/performance/tracing)
- [Room Database](https://developer.android.com/training/data-storage/room)

## 🎯 Use Cases

1. **Research:** Nghiên cứu query patterns và performance impact
2. **Testing:** Test query-in-loop detection tools
3. **Education:** Dạy học về database anti-patterns
4. **Benchmarking:** So sánh different query strategies
5. **Tool Development:** Develop automated detectors

## 📄 License

Free to use for educational and research purposes.

## 🙋 Support

Nếu cần help:
1. Check logcat: `adb logcat`
2. Check trace file size: `adb shell ls -lh /data/misc/perfetto-traces/`
3. Verify app permissions
4. Try on different device/emulator

---

**Note:** App này tạo ra intentional bad patterns cho testing purposes. Không nên sử dụng các patterns này trong production code!
