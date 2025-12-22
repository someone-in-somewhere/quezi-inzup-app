# 🚀 Quick Start Guide

## Bắt đầu nhanh trong 5 phút

### 1️⃣ Build & Install (2 phút)

```bash
# Vào thư mục project
cd QueryInLoopTestApp

# Build APK
./gradlew assembleDebug

# Install
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 2️⃣ Chạy App & Seed Data (1 phút)

1. Mở app "Query Loop Test" trên điện thoại
2. Ấn nút **"0. Seed Database"**
3. Chờ message "✅ Database seeded successfully"

### 3️⃣ Record Trace (30 giây)

**Option A: Dùng script tự động**
```bash
./capture_trace.sh
# Chọn option 4 (Quick capture)
```

**Option B: Manual**
```bash
# Terminal 1: Start recording
adb shell perfetto -o /data/misc/perfetto-traces/trace -t 30s \
  sched freq idle am wm gfx view binder_driver hal dalvik camera input res memory database

# Ngay lập tức chuyển sang bước 4
```

### 4️⃣ Chạy Test Cases (30 giây)

Trong khi recording, ấn các nút theo thứ tự:

1. ✅ **Seed Database** (nếu chưa làm)
2. 🔴 **Basic Query in Loop (BAD)** 
3. 🟢 **Batch Query (GOOD)**
4. 🔴 **Nested Query in Loop (BAD)**
5. 🟢 **JOIN Query (GOOD)**

### 5️⃣ Xem Kết Quả (1 phút)

```bash
# Pull trace (nếu dùng manual)
adb pull /data/misc/perfetto-traces/trace ./my_trace.perfetto

# Mở Perfetto UI
open https://ui.perfetto.dev
# Kéo thả file trace vào
```

## 🔍 Điều gì sẽ thấy trong Perfetto?

### BAD Pattern (Query in Loop):
```
Timeline: |_|_|_|_|_|_|_|_|_|_|  (nhiều bars nhỏ)
Duration: ~500-800ms
Queries:  50 queries
```

### GOOD Pattern (Batch Query):
```
Timeline: |___________________|  (1 bar lớn)
Duration: ~20-50ms
Queries:  1 query
```

### Key Indicators:
- 🔍 Tìm sections tên `BAD_QueryInLoop_*`
- 📊 Check counter `QueryCount` (tăng 50 lần vs 1 lần)
- ⚡ So sánh duration (BAD ~20x chậm hơn GOOD)

## 💡 Tips

### Nếu không có trace data:
```bash
# Try with root
adb root
adb shell perfetto ...
```

### Nếu app crash:
```bash
# Check logs
adb logcat | grep QueryInLoop

# Clear and retry
adb shell pm clear com.example.queryinlooptest
```

### Để record lại:
```bash
# Chỉ cần chạy lại script
./capture_trace.sh
```

## 📱 Screenshots Mong Đợi

### App UI:
```
┌─────────────────────────────────┐
│  📊 Current Database State:     │
│                                 │
│  - Users: 100                   │
│  - Departments: 5               │
│  - Products: 50                 │
│  - Orders: 200                  │
└─────────────────────────────────┘

Test Cases:
┌─────────────────────────────────┐
│ 1. Basic Query in Loop (BAD)    │
│    N+1 problem - 50 queries     │
└─────────────────────────────────┘
┌─────────────────────────────────┐
│ 7. Batch Query (GOOD)           │
│    Single query with WHERE IN   │
└─────────────────────────────────┘
```

### Perfetto UI:
```
Timeline View:
─────────────────────────────────────────────
|  BAD_QueryInLoop_Basic  |
  |_|_|_|_|_|_|_|_|_|_|... (50 times)
─────────────────────────────────────────────
|  GOOD_BatchQuery  |
  |_________________________|  (1 time)
─────────────────────────────────────────────

Counter View:
QueryCount ↗↗↗↗↗↗↗↗  (steep rise for BAD)
QueryCount ↗          (single step for GOOD)
```

## 🎯 Expected Results

| Test Case | Queries | Duration | Pattern |
|-----------|---------|----------|---------|
| Test 1 (BAD) | 50 | ~600ms | N+1 |
| Test 7 (GOOD) | 1 | ~30ms | Batch |
| **Ratio** | **50x** | **20x** | - |

## 📚 Tài Liệu Thêm

- 📖 README.md - Full documentation
- 📊 ANALYSIS_GUIDE.md - Perfetto SQL queries
- 🔧 capture_trace.sh - Automation script

## ❓ Troubleshooting

**Q: Không thấy trace file?**
```bash
# Check permissions
adb shell ls -la /data/misc/perfetto-traces/
```

**Q: App không chạy được test?**
```bash
# Check if seeded
# Tap "12. Show DB Stats" to verify
```

**Q: Perfetto UI không load trace?**
- File có thể bị corrupt
- Try recording again với shorter duration
- Check file size > 0

## 🎉 Kết quả mong đợi

Sau khi hoàn thành, bạn sẽ có:

✅ 1 Android app hoạt động với database đầy đủ
✅ 1 trace file với các query patterns 
✅ Data để test query-in-loop detection
✅ Visual evidence của performance difference
✅ SQL queries để analyze patterns

---

**Total time: ~5 phút** ⏱️

Happy tracing! 🎉
