# Battery Manager (Kotlin + Jetpack Compose + Material 3)

App Android quản lý pin: đo dòng sạc/xả, mAh, nhiệt độ, điện áp, lịch sử các phiên sạc/xả,
và (khi đủ dữ liệu) % sức khỏe pin + thời lượng pin khi bật/tắt màn hình.

## Luồng app
1. Mở app lần đầu → nhập dung lượng pin thiết kế (mAh).
2. Vào trang chủ → app bắt buộc tắt tối ưu pin (hộp thoại không đóng được tới khi cho phép).
3. Dịch vụ foreground ghi mẫu định kỳ + khi đổi trạng thái sạc / bật-tắt màn hình, lưu SQLite.

## Build
- Android Studio: mở thư mục này → Run.
- GitHub Actions: push lên GitHub, workflow `.github/workflows/build.yml` tự build `app-debug.apk`
  (tab Actions → artifact `BatteryManager-debug-apk`).
- Dòng lệnh: `gradle assembleDebug` (Gradle 8.9, JDK 17) hoặc `./gradlew assembleDebug` nếu có wrapper.

## Cách tính
- **Dòng sạc/xả**: `BATTERY_PROPERTY_CURRENT_NOW` (dấu suy ra theo trạng thái cắm sạc; đơn vị tự nhận µA/mA, chỉnh được trong Cài đặt).
- **mAh**: chênh lệch `CHARGE_COUNTER`; nếu máy không hỗ trợ thì tích phân dòng điện.
- **Sức khỏe pin**: dung lượng thực ≈ tổng mAh / tổng % thay đổi qua các phiên sạc/xả (cần ≥ 30% cộng dồn), chia cho dung lượng thiết kế.
- **Bật/tắt màn hình**: mAh/giờ khi xả pin theo trạng thái màn hình (cần ≥ 30 phút mỗi loại) → số giờ = dung lượng / mAh mỗi giờ.
