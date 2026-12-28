package com.thesis.backend.service.excel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.excel.request.ExcelImportRequest;
import com.thesis.backend.dto.excel.request.ExcelRowRequest;
import com.thesis.backend.dto.excel.response.ExcelColumnResponse;
import com.thesis.backend.dto.excel.response.ExcelImportResponse;
import com.thesis.backend.dto.excel.response.ExcelRowResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductCategory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductCategoryRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.excel.ExcelService.ExcelColumn;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.product.ProductService.ProductServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Limits;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EExcelColumnType;
import com.thesis.backend.shared.enums.EExcelImport;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.util.Money;

import lombok.RequiredArgsConstructor;

/**
 * NHẬP TỪ EXCEL. Hai loại file: danh sách sản phẩm, và danh sách hàng nhà phân phối vừa chở tới.
 *
 * Quy trình luôn là: đọc file -> kiểm tra từng ô -> người dùng xem lại và sửa ngay trên màn hình -> mới lưu.
 * Một ô còn lỗi thì không lưu dòng nào, để không có chuyện nhập được nửa file.
 * File hàng nhập chỉ đọc và kiểm tra ở đây, còn lưu thì đi qua StockReceiptService như phiếu gõ tay.
 */
@Service
@RequiredArgsConstructor
public class ExcelImportService {
    private final ExcelService _excelService;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;
    private final ShopRepository _shopRepository;
    private final ProductRepository _productRepository;
    private final ProductCategoryRepository _productCategoryRepository;
    private final StockRepository _stockRepository;
    private final AccountRepository _accountRepository;
    private final CacheService _cacheService;

    @Transactional(readOnly = true)
    public byte[] getTemplate(UserHeader user, UUID shopId, EExcelImport type) {
        ExcelImportServiceExtension.checkRole(_shopRepository, user, shopId, type);

        return _excelService.createTemplate(type.getComment(), ExcelImportServiceExtension.getColumns(type));
    }

    @Transactional(readOnly = true)
    public ExcelImportResponse read(UserHeader user, UUID shopId, EExcelImport type, MultipartFile file) {
        ExcelImportServiceExtension.checkRole(_shopRepository, user, shopId, type);

        List<ExcelRowRequest> rows = _excelService.read(file, ExcelImportServiceExtension.getColumns(type));
        return ExcelImportServiceExtension.toResponse(type, 0, ExcelImportServiceExtension.checkRows(
                _productRepository, _productCategoryRepository, _stockRepository, shopId, type, rows));
    }

    @Transactional(readOnly = true)
    public ExcelImportResponse check(UserHeader user, UUID shopId, EExcelImport type, ExcelImportRequest request) {
        ExcelImportServiceExtension.checkRole(_shopRepository, user, shopId, type);

        return ExcelImportServiceExtension.toResponse(type, 0, ExcelImportServiceExtension.checkRows(
                _productRepository, _productCategoryRepository, _stockRepository, shopId, type, request.getRows()));
    }

    /**
     * Lưu danh sách sản phẩm đã xem lại. Danh mục nào chưa có thì tạo luôn.
     *
     * @throws ResponseStatusException 409 khi danh sách này vừa được lưu rồi (bấm Lưu hai lần). Không chặn thì mỗi món
     *                                 thành hai sản phẩm với hai mã khác nhau
     */
    @Transactional
    public ExcelImportResponse importProducts(UserHeader user, UUID shopId, ExcelImportRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        if (request.getClientRequestId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EMPTY_CLIENT_REQUEST_ID);
        }

        List<ExcelRowResponse> rows = ExcelImportServiceExtension.checkProducts(_productRepository,
                _productCategoryRepository, shopId, request.getRows());
        if (ExcelImportServiceExtension.hasError(rows)) {
            return ExcelImportServiceExtension.toResponse(EExcelImport.PRODUCT, 0, rows);
        }

        // Đánh dấu "danh sách này đang lưu". Chỉ yêu cầu đầu tiên đánh dấu được, yêu cầu thứ hai bị từ chối
        String importKey = CacheKey.EXCEL_IMPORT + ":" + shopId + ":" + request.getClientRequestId();
        if (!_cacheService.setIfAbsent(importKey, true, CacheKey.DEFAULT_EXPIRATION)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.EXCEL_ALREADY_IMPORTED);
        }
        try {
            saveProducts(user, shop, rows);
        } catch (RuntimeException e) {
            // Lưu hỏng thì bỏ đánh dấu, để người dùng sửa xong còn bấm lại được
            _cacheService.delete(importKey);
            throw e;
        }

        return ExcelImportServiceExtension.toResponse(EExcelImport.PRODUCT, rows.size(), List.of());
    }

    private void saveProducts(UserHeader user, Shop shop, List<ExcelRowResponse> rows) {
        Map<String, ProductCategory> categories = ExcelImportServiceExtension.getCategories(
                _productCategoryRepository, shop.getId());
        for (ExcelRowResponse row : rows) {
            String name = row.getValues().get(ExcelImportServiceExtension.CATEGORY);
            if (!name.isEmpty()) {
                // computeIfAbsent: chưa có trong danh sách thì chạy hàm bên phải để tạo, có rồi thì thôi
                categories.computeIfAbsent(ExcelImportServiceExtension.toCategoryKey(name),
                        key -> _productCategoryRepository.save(ProductCategory.builder()
                                .shop(shop)
                                .name(name)
                                .build()));
            }
        }

        List<String> codes = ProductServiceExtension.resolveCodes(_productRepository, _codeService, shop.getId(),
                rows.stream().map(row -> row.getValues().get(ExcelImportServiceExtension.CODE)).toList());
        for (int index = 0; index < rows.size(); index++) {
            Map<String, String> values = rows.get(index).getValues();
            String description = values.get(ExcelImportServiceExtension.DESCRIPTION);
            Product product = _productRepository.save(Product.builder()
                    .shop(shop)
                    .productCategory(categories.get(ExcelImportServiceExtension.toCategoryKey(
                            values.get(ExcelImportServiceExtension.CATEGORY))))
                    .code(codes.get(index))
                    .name(values.get(ExcelImportServiceExtension.NAME))
                    .description(description.isEmpty() ? null : description)
                    .salePrice(ExcelImportServiceExtension.toLong(values.get(ExcelImportServiceExtension.SALE_PRICE)))
                    .costPrice(ExcelImportServiceExtension.toLong(values.get(ExcelImportServiceExtension.COST_PRICE)))
                    .unitName(ProductServiceExtension.resolveUnitName(values.get(ExcelImportServiceExtension.UNIT)))
                    .hasStock(ExcelImportServiceExtension.toBoolean(
                            values.get(ExcelImportServiceExtension.HAS_STOCK)))
                    .minStock(ProductServiceExtension.resolveMinStock(ExcelImportServiceExtension.toDecimal(
                            values.get(ExcelImportServiceExtension.MIN_STOCK))))
                    .build());
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, product.getId(), ActionMessage.CREATE,
                    ProductServiceExtension.toHistoryInfo(product, List.of()));
            StockServiceExtension.createInitial(_stockRepository, _accountRepository, user, product,
                    ExcelImportServiceExtension.toDecimal(values.get(ExcelImportServiceExtension.STOCK)));
        }
        ExcelImportServiceExtension.flush(_productRepository);
    }

    public static class ExcelImportServiceExtension {
        public static final String CODE = "code";
        public static final String NAME = "name";
        public static final String CATEGORY = "category";
        public static final String UNIT = "unit";
        public static final String SALE_PRICE = "sale_price";
        public static final String COST_PRICE = "cost_price";
        public static final String HAS_STOCK = "has_stock";
        public static final String STOCK = "stock";
        public static final String MIN_STOCK = "min_stock";
        public static final String DESCRIPTION = "description";
        public static final String AMOUNT = "amount";

        private static final int MAX_CODE_SIZE = 64;
        private static final int MAX_TEXT_SIZE = 255;
        private static final int MAX_UNIT_SIZE = 50;
        private static final int MAX_DESCRIPTION_SIZE = 2000;
        private static final BigDecimal MAX_QUANTITY = new BigDecimal(Limits.MAX_QUANTITY);
        private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d{1,11}");
        /** Số lượng: 2 hoặc 2.5 hoặc 2,5. Tối đa 2 số lẻ, nên "1.500" bị báo lỗi chứ không hiểu nhầm thành 1,5. */
        private static final Pattern DECIMAL_PATTERN = Pattern.compile("\\d{1,7}([.,]\\d{1,2})?");
        private static final Set<String> YES_VALUES = Set.of("có", "co", "x", "1", "true", "yes");
        private static final Set<String> NO_VALUES = Set.of("không", "khong", "0", "false", "no");

        private static final List<ExcelColumn> PRODUCT_COLUMNS = List.of(
                new ExcelColumn(CODE, "Mã sản phẩm", EExcelColumnType.TEXT, false,
                        "Tối đa 64 ký tự, không trùng mã đã có. Để trống để tự cấp mã."),
                new ExcelColumn(NAME, "Tên sản phẩm", EExcelColumnType.TEXT, true, "Tối đa 255 ký tự."),
                new ExcelColumn(CATEGORY, "Danh mục", EExcelColumnType.TEXT, false,
                        "Tên danh mục. Danh mục chưa có sẽ được tạo mới."),
                new ExcelColumn(UNIT, "Đơn vị", EExcelColumnType.TEXT, false,
                        "Ví dụ: cái, bộ, m², mét. Để trống là cái."),
                new ExcelColumn(SALE_PRICE, "Giá bán", EExcelColumnType.NUMBER, false,
                        "Số nguyên, không có dấu chấm. Để trống là 0."),
                new ExcelColumn(COST_PRICE, "Giá nhập", EExcelColumnType.NUMBER, false,
                        "Số nguyên, không có dấu chấm. Để trống là 0."),
                new ExcelColumn(HAS_STOCK, "Theo dõi tồn", EExcelColumnType.BOOLEAN, false,
                        "Để trống là Có. Ghi Không cho thứ không đếm được, ví dụ công lắp đặt."),
                new ExcelColumn(STOCK, "Tồn ban đầu", EExcelColumnType.DECIMAL, false,
                        "Tối đa 2 số lẻ, ví dụ 20.5. Để trống là 0."),
                new ExcelColumn(MIN_STOCK, "Ngưỡng sắp hết", EExcelColumnType.DECIMAL, false,
                        "Tồn từ mức này trở xuống thì nhắc nhập hàng. Để trống là 0."),
                new ExcelColumn(DESCRIPTION, "Mô tả", EExcelColumnType.TEXT, false, "Không bắt buộc, tối đa 2.000 ký tự."));

        private static final List<ExcelColumn> STOCK_COLUMNS = List.of(
                new ExcelColumn(CODE, "Mã sản phẩm", EExcelColumnType.TEXT, true, "Mã sản phẩm đã có trong danh sách."),
                new ExcelColumn(AMOUNT, "Số lượng", EExcelColumnType.DECIMAL, true,
                        "Lớn hơn 0, tối đa 2 số lẻ, ví dụ 12.5."),
                new ExcelColumn(COST_PRICE, "Giá nhập", EExcelColumnType.NUMBER, true,
                        "Giá nhập một đơn vị, số nguyên, không có dấu chấm."));

        private ExcelImportServiceExtension() {
        }

        /** Danh sách sản phẩm thì chỉ chủ được nhập. Hàng mới chở tới thì nhân viên cũng nhập được. */
        public static void checkRole(ShopRepository shopRepository, UserHeader user, UUID shopId, EExcelImport type) {
            if (type == EExcelImport.PRODUCT) {
                ShopServiceExtension.getManagedShop(shopRepository, user, shopId);
            } else {
                ShopServiceExtension.getWorkingShop(shopRepository, user, shopId);
            }
        }

        public static List<ExcelColumn> getColumns(EExcelImport type) {
            return type == EExcelImport.PRODUCT ? PRODUCT_COLUMNS : STOCK_COLUMNS;
        }

        public static ExcelImportResponse toResponse(EExcelImport type, int importedCount,
                List<ExcelRowResponse> rows) {
            return ExcelImportResponse.builder()
                    .importedCount(importedCount)
                    .columns(getColumns(type).stream()
                            .map(column -> new ExcelColumnResponse(column.name(), column.label(), column.type(),
                                    column.required()))
                            .toList())
                    .rows(rows)
                    .build();
        }

        public static boolean hasError(List<ExcelRowResponse> rows) {
            return rows.stream().anyMatch(row -> !row.getErrors().isEmpty());
        }

        public static List<ExcelRowResponse> checkRows(ProductRepository productRepository,
                ProductCategoryRepository productCategoryRepository, StockRepository stockRepository, UUID shopId,
                EExcelImport type, List<ExcelRowRequest> requests) {
            if (type == EExcelImport.PRODUCT) {
                return checkProducts(productRepository, productCategoryRepository, shopId, requests);
            }
            Map<String, Product> products = productRepository.findByShopIdAndCodeIn(shopId, getCodes(requests))
                    .stream()
                    .collect(Collectors.toMap(Product::getCode, Function.identity()));
            Map<UUID, BigDecimal> stocks = StockServiceExtension.getCurrentStocks(stockRepository,
                    products.values().stream().map(Product::getId).toList());
            return checkStocks(products, stocks, requests);
        }

        public static List<ExcelRowResponse> checkProducts(ProductRepository productRepository,
                ProductCategoryRepository productCategoryRepository, UUID shopId, List<ExcelRowRequest> requests) {
            Set<String> existingCodes = productRepository.findByShopIdAndCodeIn(shopId, getCodes(requests)).stream()
                    .map(Product::getCode)
                    .collect(Collectors.toSet());
            Map<String, Long> codeCounts = requests.stream()
                    .map(request -> normalize(request.getValues().get(CODE)))
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            Set<String> categories = getCategories(productCategoryRepository, shopId).keySet();

            List<ExcelRowResponse> rows = new ArrayList<>();
            for (ExcelRowRequest request : requests) {
                ExcelRowResponse row = toRow(request, PRODUCT_COLUMNS);
                if (row.getValues().get(HAS_STOCK).isEmpty()) {
                    row.getValues().put(HAS_STOCK, ExcelService.YES);
                }
                setDefaultPrice(row, SALE_PRICE);
                setDefaultPrice(row, COST_PRICE);
                String code = row.getValues().get(CODE);
                checkSize(row, CODE, MAX_CODE_SIZE, ErrorMessage.PRODUCT_INVALID_CODE_SIZE);
                if (!code.isEmpty() && existingCodes.contains(code)) {
                    addError(row, CODE, ErrorMessage.PRODUCT_CODE_EXISTS);
                }
                if (!code.isEmpty() && codeCounts.get(code) > 1) {
                    addError(row, CODE, ErrorMessage.EXCEL_DUPLICATED_CODE);
                }
                checkSize(row, NAME, MAX_TEXT_SIZE, ErrorMessage.NAME_INVALID_SIZE);
                checkSize(row, CATEGORY, MAX_TEXT_SIZE, ErrorMessage.EXCEL_INVALID_TEXT_SIZE);
                checkSize(row, UNIT, MAX_UNIT_SIZE, ErrorMessage.PRODUCT_INVALID_UNIT_SIZE);
                checkSize(row, DESCRIPTION, MAX_DESCRIPTION_SIZE, ErrorMessage.PRODUCT_INVALID_DESCRIPTION_SIZE);
                checkRange(row, SALE_PRICE, 0, Limits.MAX_MONEY, ErrorMessage.PRODUCT_INVALID_PRICE);
                checkRange(row, COST_PRICE, 0, Limits.MAX_MONEY, ErrorMessage.PRODUCT_INVALID_PRICE);
                checkQuantity(row, STOCK, false, ErrorMessage.STOCK_INVALID_INITIAL);
                checkQuantity(row, MIN_STOCK, false, ErrorMessage.STOCK_INVALID_MIN);
                String category = row.getValues().get(CATEGORY);
                if (!category.isEmpty() && !row.getErrors().containsKey(CATEGORY)
                        && !categories.contains(toCategoryKey(category))) {
                    row.getNotes().put(CATEGORY, "Danh mục mới");
                }
                BigDecimal stock = toDecimal(row.getValues().get(STOCK));
                if (stock != null && stock.signum() > 0 && ExcelService.NO.equals(row.getValues().get(HAS_STOCK))) {
                    addError(row, STOCK, ErrorMessage.EXCEL_STOCK_DISABLED);
                }
                rows.add(row);
            }
            return rows;
        }

        public static void setDefaultPrice(ExcelRowResponse row, String name) {
            if (row.getValues().get(name).isEmpty()) {
                row.getValues().put(name, "0");
            }
            Long price = toLong(row.getValues().get(name));
            if (price != null && price == 0) {
                row.getNotes().put(name, "Giá đang là 0");
            }
        }

        /**
         * Kiểm tra file hàng nhập. Mỗi món chỉ được một dòng, giống phiếu nhập gõ tay.
         * Ghi chú cạnh ô cho người dùng thấy tên món và tồn sẽ đổi thế nào, để phát hiện gõ nhầm mã.
         */
        public static List<ExcelRowResponse> checkStocks(Map<String, Product> products, Map<UUID, BigDecimal> stocks,
                List<ExcelRowRequest> requests) {
            Set<String> usedCodes = new HashSet<>();
            List<ExcelRowResponse> rows = new ArrayList<>();
            for (ExcelRowRequest request : requests) {
                ExcelRowResponse row = toRow(request, STOCK_COLUMNS);
                rows.add(row);
                checkQuantity(row, AMOUNT, true, ErrorMessage.QUANTITY_INVALID);
                checkRange(row, COST_PRICE, 0, Limits.MAX_MONEY, ErrorMessage.STOCK_INVALID_COST_PRICE);
                String code = row.getValues().get(CODE);
                if (code.isEmpty()) {
                    continue;
                }
                Product product = products.get(code);
                if (product == null) {
                    addError(row, CODE, ErrorMessage.PRODUCT_NOT_FOUND);
                    continue;
                }
                row.getNotes().put(CODE, product.getName());
                if (!usedCodes.add(code)) {
                    addError(row, CODE, ErrorMessage.STOCK_RECEIPT_PRODUCT_DUPLICATED);
                }
                if (!product.getIsActive()) {
                    addError(row, CODE, ErrorMessage.PRODUCT_INACTIVE + product.getName() + ".");
                }
                if (!product.getHasStock()) {
                    addError(row, CODE, ErrorMessage.STOCK_DISABLED + product.getName() + ".");
                }
                BigDecimal amount = toDecimal(row.getValues().get(AMOUNT));
                if (amount != null && row.getErrors().isEmpty()) {
                    BigDecimal currentStock = stocks.getOrDefault(product.getId(), BigDecimal.ZERO);
                    row.getNotes().put(AMOUNT, "Tồn " + Money.formatQuantity(currentStock) + " → "
                            + Money.formatQuantity(currentStock.add(amount)));
                }
            }
            return rows;
        }

        public static ExcelRowResponse toRow(ExcelRowRequest request, List<ExcelColumn> columns) {
            ExcelRowResponse row = new ExcelRowResponse(request.getRowNumber(), new LinkedHashMap<>(),
                    new LinkedHashMap<>(), new LinkedHashMap<>());
            for (ExcelColumn column : columns) {
                String value = normalize(request.getValues().get(column.name()));
                row.getValues().put(column.name(), value);
                if (value.isEmpty()) {
                    if (column.required()) {
                        addError(row, column.name(), ErrorMessage.EXCEL_REQUIRED);
                    }
                    continue;
                }
                if (column.type() == EExcelColumnType.NUMBER && toLong(value) == null) {
                    addError(row, column.name(), ErrorMessage.EXCEL_INVALID_NUMBER);
                }
                if (column.type() == EExcelColumnType.DECIMAL && toDecimal(value) == null) {
                    addError(row, column.name(), ErrorMessage.EXCEL_INVALID_DECIMAL);
                }
                if (column.type() == EExcelColumnType.BOOLEAN) {
                    Boolean isYes = toBoolean(value);
                    if (isYes == null) {
                        addError(row, column.name(), ErrorMessage.EXCEL_INVALID_BOOLEAN);
                    } else {
                        row.getValues().put(column.name(), isYes ? ExcelService.YES : ExcelService.NO);
                    }
                }
            }
            return row;
        }

        public static Map<String, ProductCategory> getCategories(
                ProductCategoryRepository productCategoryRepository, UUID shopId) {
            Map<String, ProductCategory> categories = new HashMap<>();
            productCategoryRepository.findByShopIdOrderByName(shopId)
                    .forEach(category -> categories.putIfAbsent(toCategoryKey(category.getName()), category));
            return categories;
        }

        public static void flush(ProductRepository productRepository) {
            try {
                productRepository.flush();
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CODE_EXISTS);
            }
        }

        public static String toCategoryKey(String name) {
            return name.strip().toLowerCase();
        }

        public static Set<String> getCodes(List<ExcelRowRequest> requests) {
            Set<String> codes = new HashSet<>();
            requests.forEach(request -> codes.add(normalize(request.getValues().get(CODE))));
            codes.remove("");
            return codes;
        }

        public static String normalize(String value) {
            return value == null ? "" : value.replace("\0", "").strip();
        }

        public static Long toLong(String value) {
            return NUMBER_PATTERN.matcher(value).matches() ? Long.valueOf(value) : null;
        }

        /** "2,5" và "2.5" đều thành 2.5. Không phải số lượng hợp lệ thì trả null. */
        public static BigDecimal toDecimal(String value) {
            return DECIMAL_PATTERN.matcher(value).matches() ? new BigDecimal(value.replace(',', '.')) : null;
        }

        public static Boolean toBoolean(String value) {
            String text = value.toLowerCase();
            return YES_VALUES.contains(text) ? Boolean.TRUE : NO_VALUES.contains(text) ? Boolean.FALSE : null;
        }

        public static void checkSize(ExcelRowResponse row, String name, int maxSize, String message) {
            if (row.getValues().get(name).length() > maxSize) {
                addError(row, name, message);
            }
        }

        public static void checkRange(ExcelRowResponse row, String name, long min, long max, String message) {
            Long value = toLong(row.getValues().get(name));
            if (value != null && (value < min || value > max)) {
                addError(row, name, message);
            }
        }

        public static void checkQuantity(ExcelRowResponse row, String name, boolean isPositive, String message) {
            BigDecimal value = toDecimal(row.getValues().get(name));
            if (value != null && (value.compareTo(MAX_QUANTITY) > 0 || (isPositive && value.signum() == 0))) {
                addError(row, name, message);
            }
        }

        public static void addError(ExcelRowResponse row, String name, String message) {
            if (message != null) {
                row.getErrors().putIfAbsent(name, message);
            }
        }
    }
}
