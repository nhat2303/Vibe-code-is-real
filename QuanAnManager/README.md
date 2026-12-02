# Quản lý quán ăn (Java Swing + SQLite)

Ứng dụng desktop quản lý quán ăn: bán hàng, xuất bill có QR, quản lý món, thống kê doanh thu.

## Công nghệ
- Java 17+, Maven
- Swing + FlatLaf (giao diện phẳng, nền sáng, màu nhấn cam)
- SQLite (sqlite-jdbc) - tự tạo file `data/quanan.db` khi chạy lần đầu, có sẵn 8 món mẫu
- JFreeChart (biểu đồ), ZXing (mã QR)

## Cấu trúc thư mục
```
QuanAnManager/
├── pom.xml
├── run.sh / run.bat
└── src/main/java/com/quanan/
    ├── Main.java
    ├── model/   Product, Order, OrderItem, Cart, TopProduct
    ├── dao/     Database, ProductDao, OrderDao, SettingsDao, DataAccessException
    ├── util/    AppPaths, MoneyUtil, PasswordUtil, Theme, ImageUtil, QrUtil, Ui, BillRenderer
    └── ui/      MainFrame, SalesPanel, ProductCard, BillDialog, AdminPanel,
                 CustomizePanel, ProductDialog, DashboardPanel,
                 AppButton, RoundedPanel, ScrollablePanel
```
Khi chạy, ứng dụng tạo thêm 2 thư mục cạnh nơi chạy: `data/` (file DB) và `images/` (ảnh món, ảnh QR).

## Build và chạy
Yêu cầu: JDK 17 trở lên và Maven.

```bash
mvn clean package
java -jar target/quan-an-manager.jar
```
Hoặc chạy nhanh: `mvn compile exec:java`, hoặc chạy `run.sh` (Linux/macOS) / `run.bat` (Windows).

Trong IntelliJ IDEA: File > Open > chọn thư mục này (file `pom.xml`), đợi Maven tải thư viện,
rồi chuột phải `Main.java` > Run.

## Mật khẩu Trang Quản lý
- Mật khẩu mặc định: `admin123` (lưu trong DB dưới dạng SHA-256 + salt, không lưu plain text).
- Đổi mật khẩu: vào Trang Quản lý > tab **Tùy chỉnh** > mục "Đổi mật khẩu quản lý".
- Quên mật khẩu: xóa file `data/quanan.db` (mất dữ liệu) hoặc xóa dòng `admin_password_hash`
  trong bảng `settings`, lần chạy sau sẽ tạo lại mật khẩu mặc định `admin123`.

## Ghi chú
- Chọn "Ảnh QR thanh toán" trong tab Tùy chỉnh để dùng ảnh QR ngân hàng cố định. Chưa chọn thì bill
  tự sinh mã QR chứa nội dung hóa đơn.
- Món chưa có ảnh sẽ hiện ảnh mặc định (chữ cái đầu của tên món).
- Thêm món mới (kể cả insert thẳng vào bảng `products`): trang Bán hàng tự cập nhật mỗi lần quay lại.
