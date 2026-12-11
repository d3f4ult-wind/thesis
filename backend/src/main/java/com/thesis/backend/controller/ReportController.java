package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.order.request.SalesRankBy;
import com.thesis.backend.dto.report.request.GroupBy;
import com.thesis.backend.dto.report.response.BestSellersReport;
import com.thesis.backend.dto.report.response.ProfitReport;
import com.thesis.backend.dto.report.response.RevenueReport;
import com.thesis.backend.dto.report.response.SlowMovingReport;
import com.thesis.backend.service.report.ExcelExportService;
import com.thesis.backend.service.report.ReportService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER BÁO CÁO – /api/reports/...
 * Chỉ vai trò CHỦ (OWNER) được gọi – luật nằm ở config/SecurityConfig (D15); người khác nhận 403 FORBIDDEN.
 * Mô tả cho frontend: design/frontendInstruction.md mục 4.9.
 *
 * Tham số ngày dạng "YYYY-MM-DD" (@DateTimeFormat(iso = DATE)); Spring tự đổi chữ "WEEK", "REVENUE"... thành enum.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class ReportController extends BaseController {

    private final ReportService _reportService;
    private final ExcelExportService _excelExportService;

    /** GET /api/reports/revenue?from=2026-11-01&to=2026-11-30&groupBy=WEEK – doanh thu theo kỳ (mặc định gộp theo ngày). */
    @GetMapping("/revenue")
    public RevenueReport revenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") GroupBy groupBy) {
        return _reportService.revenue(from, to, groupBy);
    }

    /**
     * GET /api/reports/best-sellers?from=&to=&limit=10&rankBy=QUANTITY – hàng bán chạy.
     *
     * @param limit  mặc định 10 (1–100)
     * @param rankBy QUANTITY (mặc định) hoặc REVENUE
     */
    @GetMapping("/best-sellers")
    public BestSellersReport bestSellers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "QUANTITY") SalesRankBy rankBy) {
        return _reportService.bestSellers(from, to, limit, rankBy);
    }

    /**
     * GET /api/reports/slow-moving?days=30 – hàng bán chậm.
     *
     * @param days không gửi = theo cấu hình (30 ngày). Integer (chữ hoa) để có thể null.
     */
    @GetMapping("/slow-moving")
    public SlowMovingReport slowMoving(@RequestParam(required = false) Integer days) {
        return _reportService.slowMoving(days);
    }

    /** GET /api/reports/gross-profit?from=&to=&groupBy=MONTH – lợi nhuận gộp (mặc định gộp theo ngày). */
    @GetMapping("/gross-profit")
    public ProfitReport grossProfit(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") GroupBy groupBy) {
        return _reportService.grossProfit(from, to, groupBy);
    }

    /**
     * GET /api/reports/revenue/export?from=2026-11-01&to=2026-11-30 – tải file Excel "Sổ doanh thu bán hàng hóa,
     * dịch vụ" mẫu S1a-HKD (F16), mỗi ngày một dòng. Chi tiết bố cục: service/report/ExcelExportService.
     *
     * Trả về ResponseEntity<byte[]> = nội dung file nhị phân, kèm 2 header:
     *   Content-Disposition: attachment; filename="..."  -> trình duyệt TẢI VỀ thay vì mở
     *   Content-Type: kiểu file Excel .xlsx
     */
    @GetMapping("/revenue/export")
    public ResponseEntity<byte[]> exportRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] file = _excelExportService.exportRevenueS1a(from, to);
        String name = "so-doanh-thu_" + from + "_" + to + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }
}
