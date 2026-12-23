package com.thesis.backend.controller;

import com.thesis.backend.config.AppProperties;
import com.thesis.backend.dto.shop.response.ShopInfoResponse;
import com.thesis.backend.shared.controller.BaseController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONTROLLER THÔNG TIN CỬA HÀNG (thêm 21/12/2026 – in hóa đơn bán hàng, design/decisions.md D25).
 *
 * GET /api/shop – tên, dòng giới thiệu ngành hàng, địa chỉ, số điện thoại, mã số thuế để trang invoice.html in ở đầu hóa đơn.
 * Ai gọi được: CHỦ và NHÂN VIÊN (SecurityConfig: "/api/**" -> OWNER, STAFF – không phải sửa SecurityConfig).
 *
 * Không có service riêng vì chỉ đọc cấu hình (AppProperties), không có nghiệp vụ hay truy vấn CSDL.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class ShopController extends BaseController {

    // Cấu hình "app.*" (config/AppProperties) – Spring tự truyền vào nhờ @RequiredArgsConstructor.
    private final AppProperties _props;

    /**
     * Thông tin cửa hàng để in hóa đơn.
     *
     * Ví dụ: GET /api/shop -> {"name":"Cửa hàng VLXD ABC","description":null,"address":"Số 1 phố X, phường Y","phone":"0900.000.001",...}
     */
    @GetMapping("/shop")
    public ShopInfoResponse shop() {
        return ShopInfoResponse.from(_props.shop());
    }
}
