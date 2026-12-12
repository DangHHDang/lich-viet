# Lịch Việt

Lịch âm dương Việt Nam cho BlackBerry 10 (Q20, Q10, Passport…), chạy trong Android runtime của BB10 (Android 4.3). Chạy hoàn toàn trên máy, không cần mạng.

- Tờ lịch ngày như lịch bloc: ngày dương, thứ, ngày âm có hình trăng, can chi năm tháng ngày, tiết khí, một câu ca dao, tục ngữ hoặc danh ngôn mỗi ngày (372 câu, cả năm không lặp).
- Ngày lễ Việt Nam, mỗi dịp một màu giấy và một hình riêng (Tết, ông Công ông Táo, Giỗ Tổ, Trung thu, Vu Lan, 30/4, 2/9, Noel…); ngày thường có hoa của tháng.
- Lịch tháng có ngày âm, vuốt hoặc dùng trackpad để lật ngày, lật tháng.
- Sự kiện lặp theo âm lịch (giỗ, rằm, mùng 1) hoặc dương lịch; thêm nhanh bằng một dòng: "Giỗ ông 12/3 âm", "họp 9h thứ 2".
- Nhắc lịch qua Hub; 7:00 sáng ngày lễ, mùng 1, rằm hay ngày có sự kiện, Hub báo kèm một lời chúc.
- Danh sách mọi sự kiện có tìm kiếm (không cần gõ dấu), vuốt để xóa; "Đi tới" một tháng hay tra ngày âm qua 5 năm.
- Sao lưu tự động vào `Download/LichViet-saoluu.json`, khôi phục trong Cài đặt.
- Nhập và xuất lịch bằng file .ics; giao diện Tối hoặc Sáng, 6 màu chủ đạo.

Lịch âm tính theo thuật toán thiên văn của Hồ Ngọc Đức, giờ Việt Nam (UTC+7).

Tải về: https://danghhdang.github.io/lich-viet/ (trang ở `docs/` của nhánh `v1`).

## Nhánh

- `v1`: bản cho người dùng.
- `v2`: bản phát triển. `build.ps1` đọc tên nhánh: ở `v1` ra app người dùng, ở nhánh khác ra app riêng **Lịch Việt Dev** (`com.encorelich.dev`, icon có nhãn DEV, dữ liệu riêng) cài song song, có các nút gửi thử thông báo trong Cài đặt và trang sửa sự kiện.

## Build

Không dùng Gradle: JDK và Android SDK (build-tools 35.0.1, android-18) đặt trong `D:\android`.

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1          # ra build\LichViet.apk
powershell -ExecutionPolicy Bypass -File tests\run-tests.ps1 # lịch âm, thêm nhanh, lời chúc, sự kiện tháng nhuận
powershell -ExecutionPolicy Bypass -File start-server.ps1    # tải APK về máy qua cáp USB (cổng 8004)
```

Khóa ký app (`keystore\`) không nằm trong repo; giữ bản sao riêng, mất khóa thì muốn cập nhật phải gỡ app cũ trước.

## Hình ảnh

Hình trang trí được vẽ bằng Gemini, lưu ở `art\`; `tools\import_art.py` xóa nền, cắt, thu nhỏ, nén và ghi vào `app\res\drawable-nodpi`. Icon app lấy từ `art\app_icon.png` qua `tools\make_icon.py`. Danh sách câu nói ở `tools\make_proverbs.py`, sinh ra `Proverbs.java`.
