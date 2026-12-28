package com.thesis.backend.service.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.util.NumberToTextConverter;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.excel.request.ExcelRowRequest;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.EExcelColumnType;

/** Đọc và ghi file .xlsx bằng thư viện Apache POI. Không biết gì về nghiệp vụ, chỉ lo ô, dòng và trang tính. */
@Service
public class ExcelService {
    public static final String YES = "Có";
    public static final String NO = "Không";
    public static final int MAX_ROWS = 1000;

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_ENTRY_SIZE = 50L * 1024 * 1024;

    static {
        ZipSecureFile.setMaxEntrySize(MAX_ENTRY_SIZE);
    }

    public record ExcelColumn(String name, String label, EExcelColumnType type, boolean required, String guide) {
    }

    public record ExcelSheet(String name, List<String> headers, List<List<Object>> rows) {
    }

    public record Ratio(double value) {
    }

    public byte[] createTemplate(String sheetName, List<ExcelColumn> columns) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle headerStyle = ExcelServiceExtension.createHeaderStyle(workbook);
            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
            Row header = sheet.createRow(0);
            for (int index = 0; index < columns.size(); index++) {
                ExcelColumn column = columns.get(index);
                ExcelServiceExtension.writeCell(header, index, ExcelServiceExtension.toHeader(column), headerStyle);
                sheet.setColumnWidth(index, 22 * 256);
                if (column.type() == EExcelColumnType.TEXT) {
                    sheet.setDefaultColumnStyle(index, textStyle);
                }
                if (column.type() == EExcelColumnType.BOOLEAN) {
                    DataValidationHelper helper = sheet.getDataValidationHelper();
                    sheet.addValidationData(helper.createValidation(
                            helper.createExplicitListConstraint(new String[] { YES, NO }),
                            new CellRangeAddressList(1, MAX_ROWS, index, index)));
                }
            }
            sheet.createFreezePane(0, 1);

            ExcelServiceExtension.writeSheet(workbook, new ExcelSheet("Hướng dẫn",
                    List.of("Cột", "Bắt buộc", "Kiểu dữ liệu", "Cách điền"),
                    columns.stream()
                            .map(column -> List.<Object>of(column.label(), column.required() ? YES : NO,
                                    column.type().getComment(), column.guide()))
                            .toList()),
                    headerStyle);
            return ExcelServiceExtension.toBytes(workbook);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.EXCEL_WRITE_ERROR);
        }
    }

    public byte[] createWorkbook(List<ExcelSheet> sheets) {
        try (Workbook workbook = new XSSFWorkbook()) {
            CellStyle headerStyle = ExcelServiceExtension.createHeaderStyle(workbook);
            sheets.forEach(sheet -> ExcelServiceExtension.writeSheet(workbook, sheet, headerStyle));
            return ExcelServiceExtension.toBytes(workbook);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.EXCEL_WRITE_ERROR);
        }
    }

    public List<ExcelRowRequest> read(MultipartFile file, List<ExcelColumn> columns) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_EMPTY_FILE);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_INVALID_SIZE);
        }
        try (InputStream input = file.getInputStream(); Workbook workbook = new XSSFWorkbook(input)) {
            return ExcelServiceExtension.readRows(workbook.getSheetAt(0), columns);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_INVALID_FILE);
        }
    }

    public static class ExcelServiceExtension {
        private static final int MIN_COLUMN_WIDTH = 12;
        private static final int MAX_COLUMN_WIDTH = 60;

        private ExcelServiceExtension() {
        }

        public static String toHeader(ExcelColumn column) {
            return column.required() ? column.label() + " *" : column.label();
        }

        public static String normalizeHeader(String header) {
            return header.replace("*", "").strip().toLowerCase();
        }

        public static List<ExcelRowRequest> readRows(Sheet sheet, List<ExcelColumn> columns) {
            Row header = sheet.getRow(0);
            Map<String, Integer> indexes = new HashMap<>();
            if (header != null) {
                header.forEach(cell -> indexes.putIfAbsent(normalizeHeader(readCell(cell)), cell.getColumnIndex()));
            }
            if (columns.stream().anyMatch(column -> column.required()
                    && !indexes.containsKey(normalizeHeader(column.label())))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_INVALID_HEADER);
            }

            List<ExcelRowRequest> rows = new ArrayList<>();
            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue;
                }
                Map<String, String> values = new HashMap<>();
                for (ExcelColumn column : columns) {
                    Integer index = indexes.get(normalizeHeader(column.label()));
                    values.put(column.name(), index == null ? "" : readCell(row.getCell(index)));
                }
                if (values.values().stream().allMatch(String::isEmpty)) {
                    continue;
                }
                if (rows.size() == MAX_ROWS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_TOO_MANY_ROWS);
                }
                rows.add(new ExcelRowRequest(row.getRowNum() + 1, values));
            }
            if (rows.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_EMPTY_ROWS);
            }
            return rows;
        }

        public static String readCell(Cell cell) {
            if (cell == null) {
                return "";
            }
            if (cell.getCellType() == CellType.FORMULA) {
                String result = ((XSSFCell) cell).getRawValue();
                if (result == null || result.isEmpty()) {
                    return "=" + cell.getCellFormula();
                }
            }
            CellType type = cell.getCellType() == CellType.FORMULA
                    ? cell.getCachedFormulaResultType()
                    : cell.getCellType();
            return switch (type) {
                case STRING -> cell.getStringCellValue().strip();
                case NUMERIC -> new BigDecimal(NumberToTextConverter.toText(cell.getNumericCellValue()))
                        .stripTrailingZeros()
                        .toPlainString();
                case BOOLEAN -> cell.getBooleanCellValue() ? YES : NO;
                case ERROR -> FormulaError.forInt(cell.getErrorCellValue()).getString();
                default -> "";
            };
        }

        public static CellStyle createHeaderStyle(Workbook workbook) {
            Font font = workbook.createFont();
            font.setBold(true);
            CellStyle style = workbook.createCellStyle();
            style.setFont(font);
            style.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            style.setBorderBottom(BorderStyle.THIN);
            return style;
        }

        public static CellStyle createFormatStyle(Workbook workbook, String format) {
            CellStyle style = workbook.createCellStyle();
            style.setDataFormat(workbook.createDataFormat().getFormat(format));
            return style;
        }

        public static void writeSheet(Workbook workbook, ExcelSheet data, CellStyle headerStyle) {
            Sheet sheet = workbook.createSheet(data.name());
            CellStyle numberStyle = createFormatStyle(workbook, "#,##0");
            // Số lượng có phần lẻ (2,5 m²) thì hiện phần lẻ, số chẵn thì không hiện ",00"
            CellStyle quantityStyle = createFormatStyle(workbook, "#,##0.##");
            CellStyle ratioStyle = createFormatStyle(workbook, "0.0%");
            int[] widths = new int[data.headers().size()];
            Row header = sheet.createRow(0);
            for (int index = 0; index < widths.length; index++) {
                writeCell(header, index, data.headers().get(index), headerStyle);
                widths[index] = Math.max(MIN_COLUMN_WIDTH, data.headers().get(index).length() + 2);
            }
            for (List<Object> values : data.rows()) {
                Row row = sheet.createRow(sheet.getLastRowNum() + 1);
                for (int index = 0; index < values.size(); index++) {
                    Object value = values.get(index);
                    writeCell(row, index, value,
                            switch (value) {
                                case BigDecimal quantity when quantity.stripTrailingZeros().scale() > 0 -> quantityStyle;
                                case Number number -> numberStyle;
                                case Ratio ratio -> ratioStyle;
                                case null, default -> null;
                            });
                    if (value instanceof String text) {
                        widths[index] = Math.max(widths[index], text.length() + 2);
                    }
                }
            }
            for (int index = 0; index < widths.length; index++) {
                sheet.setColumnWidth(index, Math.min(widths[index], MAX_COLUMN_WIDTH) * 256);
            }
            sheet.createFreezePane(0, 1);
        }

        public static void writeCell(Row row, int index, Object value, CellStyle style) {
            Cell cell = row.createCell(index);
            switch (value) {
                case null -> cell.setBlank();
                case Number number -> cell.setCellValue(number.doubleValue());
                case Ratio ratio -> cell.setCellValue(ratio.value());
                default -> cell.setCellValue(value.toString());
            }
            if (style != null) {
                cell.setCellStyle(style);
            }
        }

        public static byte[] toBytes(Workbook workbook) throws IOException {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            workbook.write(output);
            return output.toByteArray();
        }
    }
}
