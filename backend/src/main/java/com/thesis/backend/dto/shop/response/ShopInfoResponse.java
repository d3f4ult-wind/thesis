package com.thesis.backend.dto.shop.response;

import com.thesis.backend.config.AppProperties;
import org.springframework.util.StringUtils;

/**
 * Thông tin cửa hàng in ở phần đầu HÓA ĐƠN BÁN HÀNG (trang invoice.html – thêm 21/12/2026, design/decisions.md D25).
 * Trả về bởi GET /api/shop (controller/ShopController). Giá trị lấy từ cấu hình triển khai (biến môi trường APP_SHOP_*),
 * không lưu trong CSDL.
 *
 * Ví dụ JSON:
 *   {"name":"Cửa hàng VLXD ABC","description":"Chuyên phân phối gạch ốp lát, thiết bị vệ sinh",
 *    "address":"Số 1 phố X, phường Y","phone":"0900.000.001","taxCode":"0101234567"}
 * Trường nào chưa cấu hình thì là null -> giao diện in dòng chấm "......" để ghi tay (giống sổ S1a – D20).
 *
 * @param name        tên cửa hàng / hộ kinh doanh (APP_SHOP_NAME)
 * @param description dòng giới thiệu ngành hàng (APP_SHOP_DESCRIPTION)
 * @param address     địa chỉ (APP_SHOP_ADDRESS; trống thì lấy địa điểm kinh doanh APP_SHOP_LOCATION)
 * @param phone       số điện thoại (APP_SHOP_PHONE)
 * @param taxCode     mã số thuế (APP_SHOP_TAX_CODE)
 */
public record ShopInfoResponse(String name, String description, String address, String phone, String taxCode) {

    /**
     * Đổi cấu hình app.shop.* sang dữ liệu trả cho giao diện.
     *
     * Ví dụ: Shop(name="ABC", address="", location="Phường Y", ...) -> ShopInfoResponse(name="ABC", address="Phường Y", ...)
     *
     * @param shop cấu hình (có thể null nếu application.properties không khai báo app.shop.*)
     */
    public static ShopInfoResponse from(AppProperties.Shop shop) {
        if (shop == null) {
            return new ShopInfoResponse(null, null, null, null, null);
        }
        // Địa chỉ: ưu tiên APP_SHOP_ADDRESS, không có thì dùng địa điểm kinh doanh.
        String address = StringUtils.hasText(shop.address()) ? shop.address() : shop.location();
        return new ShopInfoResponse(clean(shop.name()), clean(shop.description()), clean(address),
                clean(shop.phone()), clean(shop.taxCode()));
    }

    /** Chuỗi rỗng / toàn khoảng trắng -> null; còn lại bỏ khoảng trắng thừa hai đầu. */
    private static String clean(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
