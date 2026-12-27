package com.thesis.backend.controller;

import com.thesis.backend.dto.activity.response.ActivityResponse;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.controller.UserHeader;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * API NHẬT KÝ THAO TÁC (25/12/2026). Chỉ có GET: nhật ký không sửa, không xoá được qua ứng dụng.
 *
 *   GET /api/activity?from=2026-12-01&to=2026-12-25   CHỦ thấy mọi việc; ADMIN chỉ thấy việc về tài khoản / đăng nhập
 *   GET /api/activity/orders/{id}                     lịch sử của một đơn hàng – chỉ CHỦ
 *
 * Quyền đặt ở config/SecurityConfig; NHÂN VIÊN gọi hai API này đều bị 403.
 */
@RestController
@RequestMapping("/api/activity")
@RequiredArgsConstructor
public class ActivityController extends BaseController {

    private final ActivityLogService _service;

    @GetMapping
    public List<ActivityResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal UserHeader me) {
        // ADMIN không được xem chuyện mua bán (D15) -> chỉ lấy nhóm tài khoản.
        return _service.list(from, to, me.role() == Role.ADMIN);
    }

    @GetMapping("/orders/{id}")
    public List<ActivityResponse> ofOrder(@PathVariable Long id) {
        return _service.ofOrder(id);
    }
}
