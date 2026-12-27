package com.thesis.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * ĐỌC CẤU HÌNH RIÊNG CỦA ỨNG DỤNG – các khoá "app.*" trong src/main/resources/application.properties
 * (bộ khung dùng file .properties; dự án gốc dùng application.yml – cùng ý nghĩa).
 *
 * Ví dụ trong application.properties:
 *   app.pin.max-attempts=5
 * thì trong Java đọc được bằng: props.pin().maxAttempts()  (= 5)
 *
 * Spring tự đổi tên kiểu "max-attempts" (gạch nối, trong file cấu hình) thành "maxAttempts" (Java).
 * Khoá app.env của bộ khung KHÔNG nằm trong record này (BaseController đọc riêng bằng @Value) – Spring bỏ qua.
 * Muốn dùng ở class nào thì "tiêm" (inject) AppProperties vào constructor của class đó.
 *
 * @param initialAccount tài khoản ADMIN tạo ở lần chạy đầu (khi CSDL chưa có tài khoản nào)
 * @param pin            cấu hình đổi người bằng PIN (D15)
 * @param login          (25/12/2026) giới hạn số lần đăng nhập sai
 * @param report         cấu hình báo cáo
 * @param shop           thông tin cửa hàng in trên file Excel và trên hóa đơn bán hàng
 * (Bản gốc có thêm "security" – khoá remember-me; đã bỏ vì chuyển sang JWT – REFACTOR.md R19.)
 */
// prefix = "app": chỉ đọc các khoá bắt đầu bằng "app." trong application.properties
@ConfigurationProperties(prefix = "app")
public record AppProperties(InitialAccount initialAccount, Pin pin, Login login, Report report, Shop shop) {

    /**
     * app.initial-account.* – tài khoản ADMIN tạo ở lần chạy đầu tiên (config/InitialDataRunner).
     * Bộ khung đăng nhập bằng SỐ ĐIỆN THOẠI nên thay "username" của bản gốc bằng "phone" (REFACTOR.md R08).
     *
     * @param phone    SĐT đăng nhập (biến môi trường APP_ADMIN_PHONE, ví dụ 0900000000)
     * @param password mật khẩu (biến môi trường APP_ADMIN_PASSWORD) – không ghi thẳng vào file để khỏi lộ
     */
    public record InitialAccount(String phone, String password) {
    }

    /**
     * app.pin.* – chống đoán mò PIN khi đổi người (service/auth/AuthService).
     *
     * @param maxAttempts  sai PIN của MỘT người bao nhiêu lần liên tiếp thì khoá đổi sang người đó
     * @param blockMinutes lần đầu khoá bao nhiêu phút (tái phạm trong 24 giờ thì khoá lâu dần – AttemptLimiter)
     */
    public record Pin(int maxAttempts, int blockMinutes) {
    }

    /**
     * app.login.* – chống dò mật khẩu ở trang đăng nhập (25/12/2026, service/auth/AuthService.login).
     *
     * @param maxAttempts  một SĐT bị gõ sai bao nhiêu lần từ CÙNG một máy thì khoá cặp "SĐT + máy đó"
     * @param blockMinutes lần đầu khoá bao nhiêu phút
     * @param maxPerIp     một máy gõ sai tổng cộng bao nhiêu lần trong 1 giờ (thử nhiều SĐT khác nhau) thì khoá máy đó
     * @param maxPerPhone  một SĐT bị gõ sai bao nhiêu lần trong 1 giờ từ MỌI máy thì khoá SĐT đó
     */
    public record Login(int maxAttempts, int blockMinutes, int maxPerIp, int maxPerPhone) {
    }

    /**
     * app.report.* – cấu hình báo cáo.
     *
     * @param slowMovingDays không bán được trong bao nhiêu ngày thì tính là "hàng bán chậm" (mặc định 30)
     */
    public record Report(int slowMovingDays) {
    }


    /**
     * app.shop.* – thông tin hộ kinh doanh in ở phần đầu sổ doanh thu mẫu S1a-HKD (F16, service/report/ExcelExportService)
     * và ở phần đầu HÓA ĐƠN BÁN HÀNG (trang invoice.html, đọc qua GET /api/shop – controller/ShopController, D25).
     * Đặt bằng biến môi trường khi triển khai (APP_SHOP_NAME, APP_SHOP_ADDRESS, APP_SHOP_TAX_CODE, APP_SHOP_LOCATION,
     * APP_SHOP_PHONE, APP_SHOP_DESCRIPTION). Để trống thì in dòng chấm "......" để chủ cửa hàng tự ghi tay (D20).
     *
     * @param name     tên hộ / cá nhân kinh doanh
     * @param address  địa chỉ (theo đăng ký)
     * @param taxCode  mã số thuế
     * @param location địa điểm kinh doanh (thường trùng địa chỉ cửa hàng)
     * @param phone       (21/12/2026) số điện thoại in trên hóa đơn, ví dụ "0900.000.001 – 0900.000.002"
     * @param description (21/12/2026) dòng giới thiệu ngành hàng in dưới tên quán trên hóa đơn,
     *                    ví dụ "Chuyên phân phối gạch ốp lát, thiết bị vệ sinh, điện nước"
     */
    public record Shop(String name, String address, String taxCode, String location, String phone, String description) {
    }
}
