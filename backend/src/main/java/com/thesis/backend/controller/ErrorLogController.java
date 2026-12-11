package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.errorlog.request.ResolveRequest;
import com.thesis.backend.dto.errorlog.response.ErrorLogDetail;
import com.thesis.backend.dto.errorlog.response.ErrorLogList;
import com.thesis.backend.dto.errorlog.response.ErrorLogSummary;
import com.thesis.backend.service.errorlog.ErrorLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * API NHẬT KÝ LỖI – chỉ QUẢN TRỊ VIÊN (đường dẫn /api/admin/** đã khoá theo vai trò ADMIN trong SecurityConfig).
 *
 *   GET  /api/admin/errors?unresolvedOnly=true  danh sách lỗi (mới nhất trước) + số lỗi chưa xử lý
 *   GET  /api/admin/errors/{id}                 chi tiết + vết lỗi
 *   POST /api/admin/errors/{id}/resolve         body {"resolved": true} – đánh dấu đã xử lý (false = mở lại)
 */
@RestController
@RequestMapping("/api/admin/errors")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class ErrorLogController extends BaseController {

    private final ErrorLogService _service;


    @GetMapping
    public ErrorLogList list(@RequestParam(defaultValue = "false") boolean unresolvedOnly) {
        return _service.list(unresolvedOnly);
    }

    @GetMapping("/{id}")
    public ErrorLogDetail get(@PathVariable Long id) {
        return _service.get(id);
    }

    @PostMapping("/{id}/resolve")
    public ErrorLogSummary resolve(@PathVariable Long id, @RequestBody(required = false) ResolveRequest req) {
        boolean resolved = req == null || req.resolved() == null || req.resolved();
        return _service.markResolved(id, resolved);
    }
}
