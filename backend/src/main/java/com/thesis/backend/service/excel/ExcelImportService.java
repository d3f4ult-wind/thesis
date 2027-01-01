package com.thesis.backend.service.excel;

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
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.request.ProductUnitTreeRequest;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductCategory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductCategoryRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.product.ProductUnitRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.excel.ExcelService.ExcelColumn;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.product.ProductService.ProductServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EExcelColumnType;
import com.thesis.backend.shared.enums.EExcelImport;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExcelImportService {
    private final ExcelService _excelService;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;
    private final ShopRepository _shopRepository;
    private final ProductRepository _productRepository;
    private final ProductCategoryRepository _productCategoryRepository;
    private final ProductUnitRepository _productUnitRepository;
    private final StockRepository _stockRepository;
    private final AccountRepository _accountRepository;

    @Transactional(readOnly = true)
    public byte[] getTemplate(UserHeader user, UUID shopId, EExcelImport type) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return _excelService.createTemplate(type.getComment(), ExcelImportServiceExtension.getColumns(type));
    }

    @Transactional(readOnly = true)
    public ExcelImportResponse read(UserHeader user, UUID shopId, EExcelImport type, MultipartFile file) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        List<ExcelRowRequest> rows = _excelService.read(file, ExcelImportServiceExtension.getColumns(type));
        return ExcelImportServiceExtension.toResponse(type, 0, ExcelImportServiceExtension.checkRows(
                _productRepository, _productCategoryRepository, _stockRepository, shopId, type, rows));
    }

    @Transactional(readOnly = true)
    public ExcelImportResponse check(UserHeader user, UUID shopId, EExcelImport type, ExcelImportRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return ExcelImportServiceExtension.toResponse(type, 0, ExcelImportServiceExtension.checkRows(
                _productRepository, _productCategoryRepository, _stockRepository, shopId, type, request.getRows()));
    }

    @Transactional
    public ExcelImportResponse importProducts(UserHeader user, UUID shopId, ExcelImportRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        List<ExcelRowResponse> rows = ExcelImportServiceExtension.checkProducts(_productRepository,
                _productCategoryRepository, shopId, request.getRows());
        if (ExcelImportServiceExtension.hasError(rows)) {
            return ExcelImportServiceExtension.toResponse(EExcelImport.PRODUCT, 0, rows);
        }

        Map<String, ProductCategory> categories = ExcelImportServiceExtension.getCategories(
                _productCategoryRepository, shopId);
        for (ExcelRowResponse row : rows) {
            String name = row.getValues().get(ExcelImportServiceExtension.CATEGORY);
            if (!name.isEmpty()) {
                categories.computeIfAbsent(ExcelImportServiceExtension.toCategoryKey(name),
                        key -> _productCategoryRepository.save(ProductCategory.builder()
                                .shop(shop)
                                .name(name)
                                .build()));
            }
        }

        List<String> codes = ProductServiceExtension.resolveCodes(_productRepository, _codeService, shopId,
                rows.stream().map(row -> row.getValues().get(ExcelImportServiceExtension.CODE)).toList());
        for (int index = 0; index < rows.size(); index++) {
            ProductCreateRequest productRequest = ExcelImportServiceExtension.toProductRequest(rows.get(index),
                    codes.get(index));
            Product product = Product.builder()
                    .shop(shop)
                    .productCategory(categories.get(ExcelImportServiceExtension.toCategoryKey(
                            rows.get(index).getValues().get(ExcelImportServiceExtension.CATEGORY))))
                    .code(productRequest.getCode())
                    .name(productRequest.getName())
                    .description(productRequest.getDescription())
                    .salePrice(productRequest.getSalePrice())
                    .costPrice(productRequest.getCostPrice())
                    .imageUrl(ProductServiceExtension.resolveImageUrl(shopId, rows.get(index).getImageUrl()))
                    .build();
            ProductServiceExtension.setStockConfig(product, productRequest.getHasStock(),
                    productRequest.getValidateStock(), productRequest.getMinStock(), productRequest.getMaxStock());
            product = _productRepository.save(product);
            product.setUnit(ProductServiceExtension.selectUnit(ProductServiceExtension.createUnits(
                    _productUnitRepository, product, productRequest.getUnit()), productRequest.getUnitName()));
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.CREATE,
                    ProductServiceExtension.toHistoryInfo(product, List.of()));
            StockServiceExtension.createInitial(_stockRepository, _accountRepository, _actionHistoryService, user,
                    product, productRequest.getStock());
        }
        ExcelImportServiceExtension.flush(_productRepository);

        return ExcelImportServiceExtension.toResponse(EExcelImport.PRODUCT, rows.size(), List.of());
    }

    @Transactional
    public ExcelImportResponse importStocks(UserHeader user, UUID shopId, EExcelImport type,
            ExcelImportRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Set<String> codes = ExcelImportServiceExtension.getCodes(request.getRows());
        Map<String, Product> products = _productRepository
                .findAllForUpdate(_productRepository.findIdsByCodes(shopId, codes), shopId)
                .stream()
                .collect(Collectors.toMap(Product::getCode, Function.identity()));
        Map<UUID, Long> stocks = new HashMap<>(StockServiceExtension.getCurrentStocks(_stockRepository,
                products.values().stream().map(Product::getId).toList()));
        List<ExcelRowResponse> rows = ExcelImportServiceExtension.checkStocks(products, new HashMap<>(stocks), type,
                request.getRows());
        if (ExcelImportServiceExtension.hasError(rows)) {
            return ExcelImportServiceExtension.toResponse(type, 0, rows);
        }

        boolean isImport = type == EExcelImport.STOCK_IMPORT;
        for (ExcelRowResponse row : rows) {
            Product product = products.get(row.getValues().get(ExcelImportServiceExtension.CODE));
            long quantity = Long.parseLong(row.getValues().get(ExcelImportServiceExtension.AMOUNT));
            long amount = isImport ? quantity : -quantity;
            long currentStock = stocks.getOrDefault(product.getId(), 0L);
            StockServiceExtension.save(_stockRepository, _accountRepository, _actionHistoryService, user, product,
                    currentStock, amount, row.getValues().get(ExcelImportServiceExtension.NOTE),
                    isImport ? ActionMessage.STOCK_IMPORT : ActionMessage.STOCK_EXPORT);
            stocks.put(product.getId(), currentStock + amount);
        }

        return ExcelImportServiceExtension.toResponse(type, rows.size(), List.of());
    }

    public static class ExcelImportServiceExtension {
        public static final String CODE = "code";
        public static final String NAME = "name";
        public static final String CATEGORY = "category";
        public static final String UNIT = "unit";
        public static final String SALE_PRICE = "sale_price";
        public static final String COST_PRICE = "cost_price";
        public static final String HAS_STOCK = "has_stock";
        public static final String VALIDATE_STOCK = "validate_stock";
        public static final String STOCK = "stock";
        public static final String MIN_STOCK = "min_stock";
        public static final String MAX_STOCK = "max_stock";
        public static final String DESCRIPTION = "description";
        public static final String AMOUNT = "amount";
        public static final String NOTE = "note";

        private static final int MAX_CODE_SIZE = 64;
        private static final int MAX_TEXT_SIZE = 255;
        private static final long MAX_AMOUNT = 1_000_000_000L;
        private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d{1,15}");
        private static final Set<String> YES_VALUES = Set.of("có", "co", "x", "1", "true", "yes");
        private static final Set<String> NO_VALUES = Set.of("không", "khong", "0", "false", "no");

        private static final List<ExcelColumn> PRODUCT_COLUMNS = List.of(
                new ExcelColumn(CODE, "Mã sản phẩm", EExcelColumnType.TEXT, false,
                        "Tối đa 64 ký tự, không trùng mã đã có. Để trống để tự cấp mã."),
                new ExcelColumn(NAME, "Tên sản phẩm", EExcelColumnType.TEXT, true, "Tối đa 255 ký tự."),
                new ExcelColumn(CATEGORY, "Danh mục", EExcelColumnType.TEXT, false,
                        "Tên danh mục. Danh mục chưa có sẽ được tạo mới."),
                new ExcelColumn(UNIT, "Đơn vị", EExcelColumnType.TEXT, false, "Ví dụ: cái, hộp, kg."),
                new ExcelColumn(SALE_PRICE, "Giá bán", EExcelColumnType.NUMBER, false,
                        "Lớn hơn hoặc bằng 0. Để trống là 0."),
                new ExcelColumn(COST_PRICE, "Giá vốn", EExcelColumnType.NUMBER, false,
                        "Lớn hơn hoặc bằng 0. Để trống là 0."),
                new ExcelColumn(HAS_STOCK, "Quản lý tồn", EExcelColumnType.BOOLEAN, false,
                        "Để trống là Không, trừ khi có điền tồn ban đầu, tối thiểu, tối đa hoặc chặn vượt mức tồn."),
                new ExcelColumn(VALIDATE_STOCK, "Chặn vượt mức tồn", EExcelColumnType.BOOLEAN, false,
                        "Chặn thao tác làm tồn vượt tối thiểu hoặc tối đa. Để trống là Không."),
                new ExcelColumn(STOCK, "Tồn ban đầu", EExcelColumnType.NUMBER, false, "Để trống là 0."),
                new ExcelColumn(MIN_STOCK, "Tồn tối thiểu", EExcelColumnType.NUMBER, false,
                        "Để trống nếu không giới hạn."),
                new ExcelColumn(MAX_STOCK, "Tồn tối đa", EExcelColumnType.NUMBER, false,
                        "Để trống nếu không giới hạn."),
                new ExcelColumn(DESCRIPTION, "Mô tả", EExcelColumnType.TEXT, false, "Không bắt buộc."));

        private static final List<ExcelColumn> STOCK_COLUMNS = List.of(
                new ExcelColumn(CODE, "Mã sản phẩm", EExcelColumnType.TEXT, true,
                        "Mã sản phẩm hoặc biến thể đã có và đang bật tồn kho."),
                new ExcelColumn(AMOUNT, "Số lượng", EExcelColumnType.NUMBER, true, "Từ 1 đến 1.000.000.000."),
                new ExcelColumn(NOTE, "Ghi chú", EExcelColumnType.TEXT, false, "Tối đa 255 ký tự."));

        private ExcelImportServiceExtension() {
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
            Map<UUID, Long> stocks = new HashMap<>(StockServiceExtension.getCurrentStocks(stockRepository,
                    products.values().stream().map(Product::getId).toList()));
            return checkStocks(products, stocks, type, requests);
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
                setDefaultHasStock(row);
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
                checkSize(row, UNIT, MAX_TEXT_SIZE, ErrorMessage.EXCEL_INVALID_TEXT_SIZE);
                checkRange(row, SALE_PRICE, 0, Long.MAX_VALUE, ErrorMessage.PRODUCT_INVALID_PRICE);
                checkRange(row, COST_PRICE, 0, Long.MAX_VALUE, ErrorMessage.PRODUCT_INVALID_PRICE);
                checkRange(row, STOCK, -MAX_AMOUNT, MAX_AMOUNT, ErrorMessage.STOCK_INVALID_INITIAL);
                String category = row.getValues().get(CATEGORY);
                if (!category.isEmpty() && !row.getErrors().containsKey(CATEGORY)
                        && !categories.contains(toCategoryKey(category))) {
                    row.getNotes().put(CATEGORY, "Danh mục mới");
                }
                checkStockConfig(row);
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

        public static void setDefaultHasStock(ExcelRowResponse row) {
            Map<String, String> values = row.getValues();
            if (!values.get(HAS_STOCK).isEmpty()) {
                return;
            }
            boolean hasStockConfig = ExcelService.YES.equals(values.get(VALIDATE_STOCK))
                    || List.of(STOCK, MIN_STOCK, MAX_STOCK).stream().anyMatch(name -> !values.get(name).isEmpty());
            values.put(HAS_STOCK, hasStockConfig ? ExcelService.YES : ExcelService.NO);
        }

        public static void checkStockConfig(ExcelRowResponse row) {
            if (List.of(HAS_STOCK, VALIDATE_STOCK, STOCK, MIN_STOCK, MAX_STOCK).stream()
                    .anyMatch(row.getErrors()::containsKey)) {
                return;
            }
            Product product = new Product();
            product.setHasStock(true);
            product.setValidateStock(false);
            String limitError = findError(() -> ProductServiceExtension.setStockConfig(product,
                    toBoolean(row.getValues().get(HAS_STOCK)), toBoolean(row.getValues().get(VALIDATE_STOCK)),
                    toLong(row.getValues().get(MIN_STOCK)), toLong(row.getValues().get(MAX_STOCK))));
            if (limitError != null) {
                addError(row, MIN_STOCK, limitError);
                return;
            }
            Long stock = toLong(row.getValues().get(STOCK));
            if (stock == null || stock == 0) {
                return;
            }
            if (!product.getHasStock()) {
                addError(row, STOCK, ErrorMessage.STOCK_DISABLED);
                return;
            }
            addError(row, STOCK, findError(() -> StockServiceExtension.applyChange(product, 0, stock)));
        }

        public static List<ExcelRowResponse> checkStocks(Map<String, Product> products, Map<UUID, Long> stocks,
                EExcelImport type, List<ExcelRowRequest> requests) {
            List<ExcelRowResponse> rows = new ArrayList<>();
            for (ExcelRowRequest request : requests) {
                ExcelRowResponse row = toRow(request, STOCK_COLUMNS);
                rows.add(row);
                checkRange(row, AMOUNT, 1, MAX_AMOUNT, ErrorMessage.STOCK_INVALID_AMOUNT);
                checkSize(row, NOTE, MAX_TEXT_SIZE, ErrorMessage.STOCK_INVALID_NOTE_SIZE);
                Product product = products.get(row.getValues().get(CODE));
                if (product == null) {
                    addError(row, CODE, ErrorMessage.PRODUCT_NOT_FOUND);
                    continue;
                }
                row.getNotes().put(CODE, product.getName());
                if (!product.getHasStock()) {
                    addError(row, CODE, ErrorMessage.STOCK_DISABLED);
                    continue;
                }
                if (row.getErrors().containsKey(AMOUNT)) {
                    continue;
                }
                long quantity = toLong(row.getValues().get(AMOUNT));
                long amount = type == EExcelImport.STOCK_IMPORT ? quantity : -quantity;
                long currentStock = stocks.getOrDefault(product.getId(), 0L);
                row.getNotes().put(AMOUNT, "Tồn " + currentStock + " → " + (currentStock + amount));
                String error = findError(() -> StockServiceExtension.applyChange(product, currentStock, amount));
                if (error == null) {
                    stocks.put(product.getId(), currentStock + amount);
                } else {
                    addError(row, AMOUNT, error);
                }
            }
            return rows;
        }

        public static ExcelRowResponse toRow(ExcelRowRequest request, List<ExcelColumn> columns) {
            ExcelRowResponse row = new ExcelRowResponse(request.getRowNumber(), new LinkedHashMap<>(),
                    new LinkedHashMap<>(), new LinkedHashMap<>(), request.getImageUrl());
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

        public static ProductCreateRequest toProductRequest(ExcelRowResponse row, String code) {
            Map<String, String> values = row.getValues();
            ProductCreateRequest request = new ProductCreateRequest();
            request.setCode(code);
            request.setName(values.get(NAME));
            request.setDescription(values.get(DESCRIPTION).isEmpty() ? null : values.get(DESCRIPTION));
            request.setSalePrice(toLong(values.get(SALE_PRICE)));
            request.setCostPrice(toLong(values.get(COST_PRICE)));
            request.setHasStock(toBoolean(values.get(HAS_STOCK)));
            request.setValidateStock(toBoolean(values.get(VALIDATE_STOCK)));
            request.setStock(toLong(values.get(STOCK)));
            request.setMinStock(toLong(values.get(MIN_STOCK)));
            request.setMaxStock(toLong(values.get(MAX_STOCK)));
            if (!values.get(UNIT).isEmpty()) {
                ProductUnitTreeRequest unit = new ProductUnitTreeRequest();
                unit.setName(values.get(UNIT));
                request.setUnit(unit);
                request.setUnitName(values.get(UNIT));
            }
            return request;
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

        public static void addError(ExcelRowResponse row, String name, String message) {
            if (message != null) {
                row.getErrors().putIfAbsent(name, message);
            }
        }

        public static String findError(Runnable action) {
            try {
                action.run();
                return null;
            } catch (ResponseStatusException e) {
                return e.getReason();
            }
        }
    }
}
