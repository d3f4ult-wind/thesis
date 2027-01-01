package com.thesis.backend.service.statistic;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.ToLongFunction;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.thesis.backend.dto.statistic.response.*;
import com.thesis.backend.repository.statistic.StatisticRepository;
import com.thesis.backend.repository.statistic.StatisticRepository.ProductRow;
import com.thesis.backend.repository.statistic.StatisticRepository.StockAlertRow;
import com.thesis.backend.service.excel.ExcelService;
import com.thesis.backend.service.excel.ExcelService.ExcelSheet;
import com.thesis.backend.service.excel.ExcelService.Ratio;
import com.thesis.backend.service.statistic.StatisticService.StatisticServiceExtension;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EStatisticPeriod;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StatisticExcelService {
    private final StatisticService _statisticService;
    private final StatisticRepository _statisticRepository;
    private final ExcelService _excelService;

    @Transactional(readOnly = true)
    public byte[] export(UserHeader user, UUID shopId, LocalDate fromDate, LocalDate toDate) {
        StatisticRevenueResponse revenue = _statisticService.getRevenue(user, shopId, fromDate, toDate);
        OffsetDateTime from = StatisticServiceExtension.toStart(fromDate);
        OffsetDateTime to = StatisticServiceExtension.toEnd(toDate);
        String keyword = StatisticServiceExtension.toPattern(null);
        StatisticTimeResponse times = _statisticService.getTimes(user, shopId, fromDate, toDate);

        return _excelService.createWorkbook(List.of(
                StatisticExcelServiceExtension.toSummarySheet(revenue, fromDate, toDate),
                StatisticExcelServiceExtension.toDetailSheet(revenue),
                StatisticExcelServiceExtension.toProductSheet(_statisticRepository.searchProducts(shopId, from, to,
                        keyword, "revenue", -1, Pageable.unpaged()).getContent()),
                StatisticExcelServiceExtension.toCategorySheet(
                        _statisticService.getCategories(user, shopId, fromDate, toDate)),
                StatisticExcelServiceExtension.toAccountSheet(
                        _statisticService.getAccounts(user, shopId, fromDate, toDate)),
                StatisticExcelServiceExtension.toStatusSheet(revenue.getStatuses()),
                StatisticExcelServiceExtension.toHourSheet(times.getHours()),
                StatisticExcelServiceExtension.toWeekdaySheet(times.getWeekdays()),
                StatisticExcelServiceExtension.toStockAlertSheet(_statisticRepository.searchStockAlerts(shopId,
                        keyword, Pageable.unpaged()).getContent())));
    }

    public static class StatisticExcelServiceExtension {
        private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MM/yyyy");
        private static final DateTimeFormatter YEAR_FORMAT = DateTimeFormatter.ofPattern("yyyy");
        private static final List<String> WEEKDAYS = List.of("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7",
                "Chủ nhật");

        private StatisticExcelServiceExtension() {
        }

        public static String formatPeriod(LocalDate date, EStatisticPeriod period) {
            return switch (period) {
                case DAY -> DAY_FORMAT.format(date);
                case MONTH -> MONTH_FORMAT.format(date);
                case YEAR -> YEAR_FORMAT.format(date);
            };
        }

        public static List<Object> toRow(Object... values) {
            return Arrays.asList(values);
        }

        public static Ratio toRatio(long value, long total) {
            return total <= 0 ? null : new Ratio((double) value / total);
        }

        public static Long toAverage(StatisticSummaryResponse summary) {
            return summary.getOrderCount() == 0
                    ? 0L
                    : Math.round((double) summary.getRevenue() / summary.getOrderCount());
        }

        public static ExcelSheet toSummarySheet(StatisticRevenueResponse revenue, LocalDate fromDate,
                LocalDate toDate) {
            StatisticSummaryResponse current = revenue.getSummary();
            StatisticSummaryResponse previous = revenue.getPreviousSummary();
            return new ExcelSheet("Tổng quan", List.of("Chỉ tiêu", "Kỳ này", "Kỳ trước"), List.of(
                    toRow("Từ ngày", DAY_FORMAT.format(fromDate), DAY_FORMAT.format(revenue.getPreviousFromDate())),
                    toRow("Đến ngày", DAY_FORMAT.format(toDate), DAY_FORMAT.format(revenue.getPreviousToDate())),
                    toRow("Doanh thu", current.getRevenue(), previous.getRevenue()),
                    toRow("Giá vốn", current.getCost(), previous.getCost()),
                    toRow("Lợi nhuận", current.getProfit(), previous.getProfit()),
                    toRow("Tỷ suất lợi nhuận", toRatio(current.getProfit(), current.getRevenue()),
                            toRatio(previous.getProfit(), previous.getRevenue())),
                    toRow("Số đơn", current.getOrderCount(), previous.getOrderCount()),
                    toRow("Số lượng bán", current.getQuantity(), previous.getQuantity()),
                    toRow("Giá trị trung bình/đơn", toAverage(current), toAverage(previous)),
                    toRow("Tổng giảm giá", current.getDiscount(), previous.getDiscount())));
        }

        public static ExcelSheet toDetailSheet(StatisticRevenueResponse revenue) {
            List<List<Object>> rows = new ArrayList<>();
            for (StatisticDetailResponse detail : revenue.getDetails()) {
                rows.add(toRow(formatPeriod(detail.getFromDate(), revenue.getPeriod()), detail.getOrderCount(),
                        detail.getQuantity(), detail.getDiscount(), detail.getRevenue(), detail.getCost(),
                        detail.getProfit()));
            }
            StatisticSummaryResponse total = revenue.getSummary();
            rows.add(toRow("Tổng", total.getOrderCount(), total.getQuantity(), total.getDiscount(),
                    total.getRevenue(), total.getCost(), total.getProfit()));
            return new ExcelSheet("Chi tiết theo " + revenue.getPeriod().getComment().toLowerCase(),
                    List.of("Thời gian", "Số đơn", "Số lượng bán", "Giảm giá", "Doanh thu", "Giá vốn", "Lợi nhuận"),
                    rows);
        }

        public static ExcelSheet toProductSheet(List<ProductRow> products) {
            return new ExcelSheet("Sản phẩm đã bán",
                    List.of("Mã sản phẩm", "Tên sản phẩm", "Đơn vị", "Số lượng bán", "Số đơn", "Doanh thu", "Giá vốn",
                            "Lợi nhuận", "Ghi chú"),
                    products.stream()
                            .map(product -> toRow(product.getProductCode(), product.getProductName(),
                                    product.getUnitName(), product.getQuantity(), product.getOrderCount(),
                                    product.getRevenue(), product.getCost(), product.getProfit(),
                                    product.getProductId() == null ? "Đã xóa" : null))
                            .toList());
        }

        public static long sum(List<StatisticCategoryResponse> categories,
                ToLongFunction<StatisticCategoryResponse> getValue) {
            return categories.stream().mapToLong(getValue).sum();
        }

        public static ExcelSheet toCategorySheet(List<StatisticCategoryResponse> categories) {
            long revenue = sum(categories, StatisticCategoryResponse::getRevenue);
            List<List<Object>> rows = new ArrayList<>();
            rows.add(toRow("Tất cả", sum(categories, StatisticCategoryResponse::getQuantity), revenue,
                    sum(categories, StatisticCategoryResponse::getProfit), toRatio(revenue, revenue)));
            List<Object> uncategorized = toRow("Không có danh mục", 0L, 0L, 0L, toRatio(0, revenue));
            for (StatisticCategoryResponse category : categories) {
                boolean isUncategorized = category.getCategoryId() == null && !category.getDeleted();
                List<Object> row = toRow(isUncategorized ? "Không có danh mục"
                        : category.getDeleted() ? "Sản phẩm đã xóa" : category.getCategoryName(),
                        category.getQuantity(), category.getRevenue(), category.getProfit(),
                        toRatio(category.getRevenue(), revenue));
                if (isUncategorized) {
                    uncategorized = row;
                } else {
                    rows.add(row);
                }
            }
            rows.add(uncategorized);
            return new ExcelSheet("Theo danh mục",
                    List.of("Danh mục", "Số lượng bán", "Doanh thu", "Lợi nhuận", "Tỷ trọng doanh thu"), rows);
        }

        public static ExcelSheet toAccountSheet(List<StatisticAccountResponse> accounts) {
            long revenue = accounts.stream().mapToLong(StatisticAccountResponse::getRevenue).sum();
            return new ExcelSheet("Theo nhân viên",
                    List.of("Nhân viên", "Số điện thoại", "Số đơn", "Doanh thu", "Lợi nhuận",
                            "Tỷ trọng doanh thu"),
                    accounts.stream()
                            .map(account -> toRow(account.getAccountName(), account.getAccountPhone(),
                                    account.getOrderCount(), account.getRevenue(), account.getProfit(),
                                    toRatio(account.getRevenue(), revenue)))
                            .toList());
        }

        public static ExcelSheet toStatusSheet(List<StatisticStatusResponse> statuses) {
            long total = statuses.stream().mapToLong(StatisticStatusResponse::getOrderCount).sum();
            return new ExcelSheet("Theo trạng thái đơn", List.of("Trạng thái", "Số đơn", "Tỷ lệ"),
                    statuses.stream()
                            .map(status -> toRow(status.getStatus().getComment(), status.getOrderCount(),
                                    toRatio(status.getOrderCount(), total)))
                            .toList());
        }

        public static ExcelSheet toHourSheet(List<StatisticTimeSlotResponse> hours) {
            return new ExcelSheet("Theo khung giờ", List.of("Khung giờ", "Số đơn", "Doanh thu"),
                    hours.stream()
                            .map(hour -> toRow(hour.getValue() + ":00 - " + hour.getValue() + ":59",
                                    hour.getOrderCount(), hour.getRevenue()))
                            .toList());
        }

        public static ExcelSheet toWeekdaySheet(List<StatisticTimeSlotResponse> weekdays) {
            return new ExcelSheet("Theo thứ trong tuần", List.of("Thứ", "Số đơn", "Doanh thu"),
                    weekdays.stream()
                            .map(weekday -> toRow(WEEKDAYS.get(weekday.getValue() - 1), weekday.getOrderCount(),
                                    weekday.getRevenue()))
                            .toList());
        }

        public static ExcelSheet toStockAlertSheet(List<StockAlertRow> products) {
            return new ExcelSheet("Cảnh báo tồn kho",
                    List.of("Mã sản phẩm", "Tên sản phẩm", "Đơn vị", "Tồn kho", "Tối thiểu", "Tối đa", "Trạng thái"),
                    products.stream()
                            .map(product -> toRow(product.getProductCode(), product.getProductName(),
                                    product.getUnitName(), product.getStock(), product.getMinStock(),
                                    product.getMaxStock(), toStockStatus(product)))
                            .toList());
        }

        public static String toStockStatus(StockAlertRow product) {
            if (product.getStock() < 0) {
                return "Tồn âm";
            }
            if (product.getStock() == 0) {
                return "Hết hàng";
            }
            return product.getMinStock() != null && product.getStock() < product.getMinStock()
                    ? "Dưới tối thiểu"
                    : "Vượt tối đa";
        }
    }
}
