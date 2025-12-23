# 📱 Hướng Dẫn Cài Đặt Trên Điện Thoại

Hướng dẫn này giúp bạn cài đặt ứng dụng Query-in-Loop Test lên điện thoại Android.

## 🎯 Yêu Cầu Hệ Thống

- **Android:** Phiên bản 8.0 (Oreo) trở lên
- **Dung lượng:** ~20MB cho app + ~50MB cho dữ liệu trace
- **Quyền:** Developer options (nếu muốn capture traces)

---

## 📦 Phương Pháp 1: Cài Đặt APK Có Sẵn (Đơn Giản Nhất)

### Bước 1: Tải APK

Nếu bạn đã có file APK (`app-debug.apk`), chuyển sang Bước 2.

Nếu chưa có, xem **Phương Pháp 2** để build từ source code.

### Bước 2: Bật "Cài Đặt Từ Nguồn Không Xác Định"

**Trên Android 8.0 - 12:**
1. Mở **Cài đặt** (Settings)
2. Vào **Bảo mật** (Security) hoặc **Quyền riêng tư** (Privacy)
3. Tìm **Cài đặt ứng dụng không xác định** (Install unknown apps)
4. Chọn ứng dụng bạn sẽ dùng để mở APK (ví dụ: Chrome, Files)
5. Bật **Cho phép từ nguồn này** (Allow from this source)

**Trên Android 13+:**
1. Mở **Cài đặt** (Settings)
2. Vào **Ứng dụng** (Apps)
3. Menu ⋮ → **Truy cập đặc biệt** (Special access)
4. **Cài đặt ứng dụng không xác định**
5. Chọn app và bật quyền

### Bước 3: Cài Đặt APK

**Cách 1: Từ File Manager**
1. Mở app **Files** hoặc **Quản lý tập tin**
2. Tìm file `app-debug.apk` (thường ở thư mục Downloads)
3. Nhấn vào file APK
4. Nhấn **Cài đặt** (Install)
5. Chờ cài đặt hoàn tất

**Cách 2: Từ ADB (Nếu có máy tính)**
```bash
adb install app-debug.apk
```

### Bước 4: Mở Ứng Dụng

1. Tìm app **"Query Loop Test"** trong app drawer
2. Mở app
3. Nhấn **"0. Seed Database"** để khởi tạo dữ liệu
4. Chờ thông báo "✅ Database seeded successfully"
5. Bây giờ bạn có thể chạy các test cases!

---

## 🛠️ Phương Pháp 2: Build Từ Source Code (Cho Developers)

### Yêu Cầu

- **Java Development Kit (JDK):** 17 hoặc 11
- **Android SDK** (hoặc Android Studio)
- **Git** (để clone repository)
- **ADB** (Android Debug Bridge)

### Bước 1: Cài Đặt Android Studio (Nếu chưa có)

1. Tải Android Studio: https://developer.android.com/studio
2. Cài đặt và mở Android Studio
3. Đi qua setup wizard để cài SDK và tools

### Bước 2: Clone Project (Nếu chưa có)

```bash
git clone <repository-url>
cd quezi-inzup-app
```

### Bước 3: Build APK

**Option A: Dùng Gradle Command Line**
```bash
# Trên Linux/Mac:
./gradlew assembleDebug

# Trên Windows:
gradlew.bat assembleDebug
```

APK sẽ được tạo tại: `app/build/outputs/apk/debug/app-debug.apk`

**Option B: Dùng Android Studio**
1. Mở Android Studio
2. File → Open → Chọn thư mục project
3. Đợi Gradle sync hoàn tất
4. Build → Build Bundle(s) / APK(s) → Build APK(s)
5. Nhấn **locate** để mở thư mục chứa APK

### Bước 4: Kết Nối Điện Thoại

1. Bật **Developer Options** trên điện thoại:
   - Vào **Cài đặt** → **Về điện thoại**
   - Nhấn **Build number** 7 lần
   - Nhập mật khẩu nếu được yêu cầu

2. Bật **USB Debugging**:
   - Vào **Cài đặt** → **Developer options**
   - Bật **USB debugging**

3. Kết nối điện thoại với máy tính qua USB

4. Trên điện thoại, cho phép USB debugging:
   - Popup sẽ hiện ra: "Allow USB debugging?"
   - Tick **Always allow from this computer**
   - Nhấn **OK**

5. Kiểm tra kết nối:
```bash
adb devices
```

Kết quả mong đợi:
```
List of devices attached
ABC123456    device
```

### Bước 5: Cài Đặt APK Lên Điện Thoại

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

Kết quả thành công:
```
Performing Streamed Install
Success
```

Nếu lỗi "INSTALL_FAILED_UPDATE_INCOMPATIBLE":
```bash
# Gỡ version cũ trước
adb uninstall com.example.queryinlooptest
# Cài lại
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Bước 6: Chạy App

```bash
# Mở app từ command line
adb shell am start -n com.example.queryinlooptest/.MainActivity

# Hoặc mở thủ công từ điện thoại
```

---

## 🔧 Troubleshooting

### ❌ "App not installed" hoặc "Installation failed"

**Nguyên nhân & Giải pháp:**

1. **Không đủ dung lượng:**
   - Xóa apps/files không cần thiết
   - Cần ít nhất 100MB trống

2. **APK bị hỏng:**
   - Tải lại APK
   - Build lại từ source

3. **Version conflict:**
   ```bash
   adb uninstall com.example.queryinlooptest
   ```

4. **Signature mismatch:**
   - Gỡ app cũ hoàn toàn
   - Khởi động lại điện thoại

### ❌ "adb: device not found"

```bash
# Kiểm tra USB cable
# Thử cổng USB khác
# Bật lại USB debugging

# Restart adb server
adb kill-server
adb start-server
adb devices
```

### ❌ "INSTALL_FAILED_INSUFFICIENT_STORAGE"

- Xóa cache: Settings → Storage → Cached data
- Xóa apps không dùng
- Chuyển files sang SD card

### ❌ App crash khi mở

```bash
# Xem logs
adb logcat | grep QueryInLoop

# Clear app data
adb shell pm clear com.example.queryinlooptest

# Reinstall
adb uninstall com.example.queryinlooptest
adb install app/build/outputs/apk/debug/app-debug.apk
```

### ❌ Gradle build failed

```bash
# Clean và rebuild
./gradlew clean
./gradlew assembleDebug

# Nếu vẫn lỗi, kiểm tra Java version
java -version
# Cần JDK 11 hoặc 17
```

---

## 📋 Checklist Cài Đặt

### Cho Người Dùng Thông Thường:
- [ ] Android 8.0+
- [ ] Có file APK
- [ ] Đã bật "Install unknown apps"
- [ ] Cài đặt APK thành công
- [ ] Mở app và seed database

### Cho Developers:
- [ ] Android Studio installed
- [ ] JDK 11 hoặc 17
- [ ] ADB configured
- [ ] USB debugging enabled
- [ ] Build APK thành công
- [ ] Install qua ADB thành công
- [ ] App chạy được

---

## 🎯 Sau Khi Cài Đặt

### Khởi Tạo Dữ Liệu (Bắt Buộc)

1. Mở app **Query Loop Test**
2. Nhấn nút **"0. Seed Database"**
3. Chờ 2-3 giây
4. Thấy toast message: "✅ Database seeded successfully"

### Verify Installation

Nhấn nút **"12. Show DB Stats"** để xem:
```
Users: 100
Departments: 5
Products: 50
Orders: 200
Categories: 5
```

Nếu thấy numbers như trên = cài đặt thành công! ✅

### Chạy Test Đầu Tiên

1. Nhấn **"1. Basic Query in Loop (BAD)"**
2. Chờ 1-2 giây
3. Xem kết quả duration hiển thị
4. Thử các test cases khác!

---

## 🚀 Tiếp Theo

Sau khi cài đặt thành công:

- 📖 Đọc **QUICKSTART.md** để học cách capture traces
- 📊 Đọc **README.md** để hiểu các test cases
- 🔍 Đọc **ANALYSIS_GUIDE.md** để phân tích Perfetto traces

---

## 📞 Cần Hỗ Trợ?

**Vấn đề thường gặp:**
1. App không cài được → Xem phần Troubleshooting
2. App crash → Check logcat
3. Không có dữ liệu → Chạy "Seed Database"
4. ADB không kết nối → Kiểm tra USB debugging

**Debug Commands:**
```bash
# Xem app có cài chưa
adb shell pm list packages | grep queryinloop

# Xem app info
adb shell dumpsys package com.example.queryinlooptest

# Clear app data
adb shell pm clear com.example.queryinlooptest

# Gỡ app
adb uninstall com.example.queryinlooptest
```

---

**Chúc bạn cài đặt thành công! 🎉**
