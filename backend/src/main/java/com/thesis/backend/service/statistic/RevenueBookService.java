package com.thesis.backend.service.statistic;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.thesis.backend.dto.statistic.response.StatisticDetailResponse;
import com.thesis.backend.dto.statistic.response.StatisticRevenueResponse;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EStatisticPeriod;
import com.thesis.backend.shared.filter.SpecificationBuilder;

import lombok.RequiredArgsConstructor;

/**
 * SỔ DOANH THU BÁN HÀNG HOÁ, DỊCH VỤ, mẫu S1a-HKD (Thông tư 152/2025/TT-BTC, dùng từ 01/01/2026).
 *
 * Tại sao có file này: khách nói mỗi tháng tự ghi doanh thu để kê khai thuế theo mẫu hộ kinh doanh dưới 1 tỷ một năm
 * và cần file Excel. File Excel 9 trang ở StatisticExcelService là để chủ xem, không đúng mẫu nộp thuế.
 *
 * Bố cục giống mẫu chính thức (Công báo số 51, ngày 23/01/2026):
 *
 *   HỘ, CÁ NHÂN KINH DOANH: ...                          Mẫu số S1a-HKD
 *   Địa chỉ: ...                                         (Kèm theo Thông tư số 152/2025/TT-BTC ...)
 *   Mã số thuế: ...
 *                       SỔ DOANH THU BÁN HÀNG HÓA, DỊCH VỤ
 *                       Địa điểm kinh doanh: ...
 *                       Kỳ kê khai: Tháng 11/2026
 *   | Ngày tháng |              Diễn giải                 |     Số tiền     |
 *   |     A      |                  B                     |        1        |
 *   | 17/11/2026 | Bán hàng hóa ngày 17/11/2026 (5 đơn)   |       3.250.000 |
 *   |            | Tổng cộng                              |      72.000.000 |
 *
 * Cách ghi: mỗi ngày có bán là một dòng, đơn đã huỷ không tính, đơn khách còn nợ vẫn tính vì hàng đã bán.
 * Con số lấy từ chính hàm getRevenue của trang Thống kê nên sổ và màn hình không thể lệch nhau.
 *
 * Thư viện Apache POI: Workbook = cả file Excel, Sheet = một trang tính, Row = một dòng, Cell = một ô,
 * CellStyle = cách trình bày của ô (chữ đậm, viền, dạng ngày, dạng tiền).
 */
@Service
@RequiredArgsConstructor
public class RevenueBookService {
    private final StatisticService _statisticService;
    private final ShopRepository _shopRepository;

    /**
     * Tạo sổ doanh thu của một kỳ.
     *
     * Ví dụ: từ 01/11/2026 tới 30/11/2026 -> file ghi "Kỳ kê khai: Tháng 11/2026", mỗi ngày có bán một dòng.
     *
     * @return nội dung file .xlsx
     * @throws org.springframework.web.server.ResponseStatusException 403 khi người gọi không phải chủ,
     *                                                                400 khi ngày cuối đứng trước ngày đầu
     */
    @Transactional(readOnly = true)
    public byte[] export(UserHeader user, UUID shopId, LocalDate fromDate, LocalDate toDate) {
        // Bước 1: kiểm tra quyền và lấy tên, địa chỉ, mã số thuế của quán
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        // Bước 2: doanh thu TỪNG NGÀY, cùng hàm với màn hình Thống kê
        StatisticRevenueResponse revenue = _statisticService.getRevenue(user, shopId, fromDate, toDate,
                EStatisticPeriod.DAY);

        // Bước 3: ngày nào không bán thì không ghi vào sổ
        List<StatisticDetailResponse> days = revenue.getDetails().stream()
                .filter(day -> day.getOrderCount() > 0)
                .toList();

        return RevenueBookServiceExtension.createWorkbook(shop, days, revenue.getSummary().getRevenue(), fromDate,
                toDate, LocalDate.now(SpecificationBuilder.VN_ZONE));
    }

    public static class RevenueBookServiceExtension {
        private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        /** Thay cho thông tin chưa điền, để chủ ghi tay sau khi in. */
        private static final String BLANK = "..................................................";

        // Độ rộng 3 cột tính bằng số ký tự. POI đo theo 1/256 ký tự nên lúc đặt phải nhân 256.
        // Cộng lại 94 ký tự là vừa bề ngang giấy A4 để dọc.
        private static final int DATE_WIDTH = 14;
        private static final int DETAIL_WIDTH = 52;
        private static final int AMOUNT_WIDTH = 28;

        /** Hai cột đầu gộp lại chứa được chừng này chữ đậm cỡ 12 trên một dòng. */
        private static final int CHARS_PER_LINE = 54;

        /** Chiều cao một dòng chữ cỡ 12, đơn vị point (72 point = 1 inch). */
        private static final float LINE_HEIGHT = 17f;

        private RevenueBookServiceExtension() {
        }

        /** Dựng file. "today" là tham số riêng để test cố định được ngày ký. */
        public static byte[] createWorkbook(Shop shop, List<StatisticDetailResponse> days, long total,
                LocalDate fromDate, LocalDate toDate, LocalDate today) {
            // try (...) tự đóng workbook khi xong, kể cả khi có lỗi giữa chừng
            try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                Styles styles = new Styles(workbook);
                Sheet sheet = workbook.createSheet("S1a-HKD");
                sheet.setColumnWidth(0, DATE_WIDTH * 256);
                sheet.setColumnWidth(1, DETAIL_WIDTH * 256);
                sheet.setColumnWidth(2, AMOUNT_WIDTH * 256);

                // Bước 1: phần đầu sổ. Dòng trong POI đếm từ 0, tức dòng 0 là dòng 1 trong Excel
                writeShopLine(sheet, 0, "HỘ, CÁ NHÂN KINH DOANH: " + orBlank(shop.getName()), styles.boldWrap);
                writeText(sheet, 0, 2, "Mẫu số S1a-HKD", styles.boldCenter);
                writeShopLine(sheet, 1, "Địa chỉ: " + orBlank(shop.getAddress()), styles.normalWrap);
                writeText(sheet, 1, 2, "(Kèm theo Thông tư số 152/2025/TT-BTC ngày 31 tháng 12 năm 2025 "
                        + "của Bộ trưởng Bộ Tài chính)", styles.italicWrap);
                // Câu chú thích dài 4 dòng chữ nên gộp 3 ô dọc lại cho đủ chỗ
                sheet.addMergedRegion(new CellRangeAddress(1, 3, 2, 2));
                writeShopLine(sheet, 2, "Mã số thuế: " + orBlank(shop.getTaxCode()), styles.normalWrap);
                sheet.createRow(3).setHeightInPoints(2 * LINE_HEIGHT);

                // Bước 2: tên sổ, căn giữa trên cả 3 cột
                writeMerged(sheet, 4, 0, "SỔ DOANH THU BÁN HÀNG HÓA, DỊCH VỤ", styles.title);
                writeMerged(sheet, 5, 0, "Địa điểm kinh doanh: " + orBlank(shop.getAddress()), styles.center);
                writeMerged(sheet, 6, 0, "Kỳ kê khai: " + formatPeriod(fromDate, toDate), styles.center);
                writeText(sheet, 8, 2, "Đơn vị tính: đồng", styles.italicRight);

                // Bước 3: tiêu đề bảng, 2 dòng như mẫu
                int headerRow = 9;
                List<String> names = List.of("Ngày tháng", "Diễn giải", "Số tiền");
                List<String> symbols = List.of("A", "B", "1");
                for (int column = 0; column < names.size(); column++) {
                    writeText(sheet, headerRow, column, names.get(column), styles.header);
                    writeText(sheet, headerRow + 1, column, symbols.get(column), styles.symbol);
                }

                // Bước 4: mỗi ngày có bán một dòng
                int rowIndex = headerRow + 2;
                for (StatisticDetailResponse day : days) {
                    Row row = sheet.createRow(rowIndex++);
                    // Ghi kiểu ngày thật chứ không ghi chữ, để Excel sắp xếp và lọc được
                    Cell dateCell = row.createCell(0);
                    dateCell.setCellValue(day.getFromDate());
                    dateCell.setCellStyle(styles.date);
                    writeCell(row, 1, "Bán hàng hóa ngày " + DATE_FORMAT.format(day.getFromDate()) + " ("
                            + day.getOrderCount() + " đơn)", styles.body);
                    writeMoney(row, day.getRevenue(), styles.money);
                }
                if (days.isEmpty()) {
                    Row row = sheet.createRow(rowIndex++);
                    writeCell(row, 0, "", styles.body);
                    writeCell(row, 1, "Không phát sinh doanh thu trong kỳ", styles.body);
                    writeCell(row, 2, "", styles.body);
                }

                // Bước 5: dòng tổng cộng
                Row totalRow = sheet.createRow(rowIndex++);
                writeCell(totalRow, 0, "", styles.totalLabel);
                writeCell(totalRow, 1, "Tổng cộng", styles.totalLabel);
                writeMoney(totalRow, total, styles.totalMoney);
                rowIndex++;

                // Bước 6: ngày lập và chỗ ký. %02d là số luôn đủ 2 chữ số, 3 -> "03"
                writeMerged(sheet, rowIndex++, 1, String.format("Ngày %02d tháng %02d năm %d", today.getDayOfMonth(),
                        today.getMonthValue(), today.getYear()), styles.italicCenter);
                writeMerged(sheet, rowIndex++, 1, "NGƯỜI ĐẠI DIỆN HỘ KINH DOANH/ CÁ NHÂN KINH DOANH",
                        styles.boldCenter);
                writeMerged(sheet, rowIndex, 1, "(Ký, ghi rõ họ tên, đóng dấu (nếu có))", styles.italicCenter);

                // Bước 7: thiết lập in giấy A4 dọc, vừa bề ngang một trang, trang nào cũng có lại tiêu đề bảng
                sheet.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
                sheet.setFitToPage(true);
                sheet.getPrintSetup().setFitWidth((short) 1);
                sheet.getPrintSetup().setFitHeight((short) 0);
                sheet.setRepeatingRows(new CellRangeAddress(headerRow, headerRow + 1, -1, -1));

                workbook.write(output);
                return output.toByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        /**
         * Viết "kỳ kê khai" cho người đọc.
         * Ví dụ: 01/11 tới 30/11/2026 -> "Tháng 11/2026". 01/10 tới 31/12/2026 -> "Quý 4/2026".
         * 01/01 tới 31/12/2026 -> "Năm 2026". Khoảng khác -> "Từ ngày 05/11/2026 đến ngày 20/11/2026".
         */
        public static String formatPeriod(LocalDate fromDate, LocalDate toDate) {
            if (fromDate.getDayOfMonth() == 1
                    && toDate.equals(fromDate.with(TemporalAdjusters.lastDayOfMonth()))) {
                return String.format("Tháng %02d/%d", fromDate.getMonthValue(), fromDate.getYear());
            }
            if (fromDate.getDayOfYear() == 1 && toDate.equals(fromDate.with(TemporalAdjusters.lastDayOfYear()))) {
                return "Năm " + fromDate.getYear();
            }
            // Quý bắt đầu ngày 1 của tháng 1, 4, 7, 10. Trừ 1 rồi chia 3 dư 0 là đúng mấy tháng đó
            boolean isQuarterStart = fromDate.getDayOfMonth() == 1 && (fromDate.getMonthValue() - 1) % 3 == 0;
            if (isQuarterStart && toDate.equals(fromDate.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth()))) {
                return "Quý " + fromDate.get(IsoFields.QUARTER_OF_YEAR) + "/" + fromDate.getYear();
            }
            return "Từ ngày " + DATE_FORMAT.format(fromDate) + " đến ngày " + DATE_FORMAT.format(toDate);
        }

        private static String orBlank(String value) {
            return value == null || value.isBlank() ? BLANK : value.trim();
        }

        private static void writeCell(Row row, int column, String value, CellStyle style) {
            Cell cell = row.createCell(column);
            cell.setCellValue(value);
            cell.setCellStyle(style);
        }

        private static void writeMoney(Row row, long amount, CellStyle style) {
            Cell cell = row.createCell(2);
            cell.setCellValue(amount);
            cell.setCellStyle(style);
        }

        private static void writeText(Sheet sheet, int rowIndex, int column, String value, CellStyle style) {
            Row row = sheet.getRow(rowIndex) == null ? sheet.createRow(rowIndex) : sheet.getRow(rowIndex);
            writeCell(row, column, value, style);
        }

        /** Ghi chữ rồi gộp từ cột đưa vào tới cột cuối. */
        private static void writeMerged(Sheet sheet, int rowIndex, int firstColumn, String value, CellStyle style) {
            writeText(sheet, rowIndex, firstColumn, value, style);
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, firstColumn, 2));
        }

        /**
         * Ghi tên hoặc địa chỉ quán vào hai cột đầu gộp lại.
         * Excel không tự tăng chiều cao cho ô gộp, nên tên dài phải tự đếm số dòng rồi đặt chiều cao.
         */
        private static void writeShopLine(Sheet sheet, int rowIndex, String value, CellStyle style) {
            writeText(sheet, rowIndex, 0, value, style);
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 1));
            // Dòng chấm để ghi tay có 50 dấu nhưng rất hẹp, nên bỏ dấu chấm ra khi đếm
            int charCount = value.replace(".", "").length();
            // Chia rồi làm tròn lên: 90 chữ / 54 -> 2 dòng
            int lineCount = Math.max(1, (charCount + CHARS_PER_LINE - 1) / CHARS_PER_LINE);
            sheet.getRow(rowIndex).setHeightInPoints(lineCount * LINE_HEIGHT);
        }
    }

    /**
     * Các kiểu trình bày dùng trong sổ. Tạo một lần rồi dùng lại, vì một file Excel chỉ chứa được một số kiểu nhất
     * định, tạo mới cho từng ô thì sổ dài sẽ lỗi.
     */
    private static final class Styles {
        private final CellStyle normalWrap;
        private final CellStyle boldWrap;
        private final CellStyle boldCenter;
        private final CellStyle center;
        private final CellStyle italicCenter;
        private final CellStyle italicWrap;
        private final CellStyle italicRight;
        private final CellStyle title;
        private final CellStyle header;
        private final CellStyle symbol;
        private final CellStyle body;
        private final CellStyle date;
        private final CellStyle money;
        private final CellStyle totalLabel;
        private final CellStyle totalMoney;

        private Styles(Workbook workbook) {
            Font normalFont = createFont(workbook, false, false, 12);
            Font boldFont = createFont(workbook, true, false, 12);
            Font italicFont = createFont(workbook, false, true, 12);
            Font titleFont = createFont(workbook, true, false, 14);

            normalWrap = createStyle(workbook, normalFont, HorizontalAlignment.LEFT, false);
            normalWrap.setWrapText(true);
            boldWrap = createStyle(workbook, boldFont, HorizontalAlignment.LEFT, false);
            boldWrap.setWrapText(true);
            boldCenter = createStyle(workbook, boldFont, HorizontalAlignment.CENTER, false);
            center = createStyle(workbook, normalFont, HorizontalAlignment.CENTER, false);
            italicCenter = createStyle(workbook, italicFont, HorizontalAlignment.CENTER, false);
            italicWrap = createStyle(workbook, italicFont, HorizontalAlignment.CENTER, false);
            italicWrap.setWrapText(true);
            italicWrap.setVerticalAlignment(VerticalAlignment.TOP);
            italicRight = createStyle(workbook, italicFont, HorizontalAlignment.RIGHT, false);
            title = createStyle(workbook, titleFont, HorizontalAlignment.CENTER, false);

            // Các ô trong bảng có viền mảnh 4 phía
            header = createStyle(workbook, boldFont, HorizontalAlignment.CENTER, true);
            symbol = createStyle(workbook, italicFont, HorizontalAlignment.CENTER, true);
            body = createStyle(workbook, normalFont, HorizontalAlignment.LEFT, true);
            date = createStyle(workbook, normalFont, HorizontalAlignment.CENTER, true);
            date.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy"));
            money = createStyle(workbook, normalFont, HorizontalAlignment.RIGHT, true);
            money.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
            totalLabel = createStyle(workbook, boldFont, HorizontalAlignment.CENTER, true);
            totalMoney = createStyle(workbook, boldFont, HorizontalAlignment.RIGHT, true);
            totalMoney.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
        }

        private static Font createFont(Workbook workbook, boolean isBold, boolean isItalic, int size) {
            Font font = workbook.createFont();
            font.setFontName("Times New Roman");
            font.setBold(isBold);
            font.setItalic(isItalic);
            font.setFontHeightInPoints((short) size);
            return font;
        }

        private static CellStyle createStyle(Workbook workbook, Font font, HorizontalAlignment alignment,
                boolean hasBorder) {
            CellStyle style = workbook.createCellStyle();
            style.setFont(font);
            style.setAlignment(alignment);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            if (hasBorder) {
                style.setBorderTop(BorderStyle.THIN);
                style.setBorderBottom(BorderStyle.THIN);
                style.setBorderLeft(BorderStyle.THIN);
                style.setBorderRight(BorderStyle.THIN);
            }
            return style;
        }
    }
}
