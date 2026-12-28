package com.thesis.backend.service.statistic;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.thesis.backend.dto.statistic.response.StatisticDetailResponse;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.service.statistic.RevenueBookService.RevenueBookServiceExtension;

/** Sổ doanh thu mẫu S1a-HKD: chữ "kỳ kê khai", các dòng ngày và dòng tổng. */
class RevenueBookTest {
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Test
    @DisplayName("Kỳ kê khai viết theo tháng, quý, năm hoặc từ ngày tới ngày")
    void formatsPeriods() {
        assertThat(RevenueBookServiceExtension.formatPeriod(FROM, TO)).isEqualTo("Tháng 11/2026");
        assertThat(RevenueBookServiceExtension.formatPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)))
                .isEqualTo("Quý 4/2026");
        assertThat(RevenueBookServiceExtension.formatPeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .isEqualTo("Năm 2026");
        assertThat(RevenueBookServiceExtension.formatPeriod(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 20)))
                .isEqualTo("Từ ngày 05/11/2026 đến ngày 20/11/2026");
        // Năm nhuận: tháng 2 có 29 ngày, tới 28 thì chưa đủ tháng
        assertThat(RevenueBookServiceExtension.formatPeriod(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 28)))
                .startsWith("Từ ngày");
    }

    @Test
    @DisplayName("Mỗi ngày một dòng, dòng cuối là tổng cộng")
    void writesOneRowPerDay() throws IOException {
        Shop shop = Shop.builder().name("Cửa hàng Minh Phát").address("12 đường Láng").taxCode("0101234567").build();
        LocalDate day = LocalDate.of(2026, 11, 17);
        StatisticDetailResponse detail = new StatisticDetailResponse(day, day, 5L, BigDecimal.TEN, 3_250_000L,
                2_000_000L, 1_250_000L, 0L);

        Sheet sheet = read(RevenueBookServiceExtension.createWorkbook(shop, List.of(detail), 3_250_000L, FROM, TO,
                LocalDate.of(2026, 12, 3)));

        assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).endsWith("Cửa hàng Minh Phát");
        assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).endsWith("0101234567");
        assertThat(sheet.getRow(6).getCell(0).getStringCellValue()).isEqualTo("Kỳ kê khai: Tháng 11/2026");
        assertThat(sheet.getRow(11).getCell(1).getStringCellValue()).isEqualTo("Bán hàng hóa ngày 17/11/2026 (5 đơn)");
        assertThat(sheet.getRow(11).getCell(2).getNumericCellValue()).isEqualTo(3_250_000);
        assertThat(sheet.getRow(12).getCell(1).getStringCellValue()).isEqualTo("Tổng cộng");
        assertThat(sheet.getRow(12).getCell(2).getNumericCellValue()).isEqualTo(3_250_000);
    }

    @Test
    @DisplayName("Kỳ không bán gì vẫn có một dòng ghi rõ, thông tin chưa điền thì để dòng chấm")
    void writesEmptyPeriod() throws IOException {
        Sheet sheet = read(RevenueBookServiceExtension.createWorkbook(Shop.builder().name("Quán").build(), List.of(),
                0, FROM, TO, TO));

        assertThat(sheet.getRow(11).getCell(1).getStringCellValue()).isEqualTo("Không phát sinh doanh thu trong kỳ");
        assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).contains("....");
    }

    private static Sheet read(byte[] file) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            return workbook.getSheetAt(0);
        }
    }
}
