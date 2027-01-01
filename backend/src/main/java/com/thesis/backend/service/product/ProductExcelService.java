package com.thesis.backend.service.product;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.entity.product.Product;
import com.thesis.backend.repository.product.ProductAttributeLinkRepository;
import com.thesis.backend.repository.product.ProductAttributeLinkRepository.AttributeRow;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.excel.ExcelService;
import com.thesis.backend.service.excel.ExcelService.ExcelSheet;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductExcelService {
    private final ExcelService _excelService;
    private final ShopRepository _shopRepository;
    private final ProductRepository _productRepository;
    private final ProductAttributeLinkRepository _productAttributeLinkRepository;
    private final StockRepository _stockRepository;

    @Transactional(readOnly = true)
    public byte[] export(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        List<Product> products = ProductExcelServiceExtension.getProducts(_productRepository, shopId, request);
        List<UUID> ids = products.stream().map(Product::getId).toList();
        Map<UUID, String> attributes = _productAttributeLinkRepository.findAttributeRows(ids).stream()
                .collect(Collectors.groupingBy(AttributeRow::getProductId,
                        Collectors.mapping(row -> row.getName() + ": " + row.getValue(), Collectors.joining(", "))));
        Map<UUID, Long> stocks = StockServiceExtension.getCurrentStocks(_stockRepository, ids);

        return _excelService.createWorkbook(List.of(
                ProductExcelServiceExtension.toSheet(products, attributes, stocks)));
    }

    public static class ProductExcelServiceExtension {
        private static final int MAX_EXPORT_ROWS = 10_000;
        private static final int MAX_CELL_SIZE = 32_767;
        private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        private static final List<String> HEADERS = List.of("Mã sản phẩm", "Tên sản phẩm", "Mã sản phẩm gốc",
                "Thuộc tính", "Danh mục", "Đơn vị", "Giá bán", "Giá vốn", "Quản lý tồn", "Chặn vượt mức tồn",
                "Tồn hiện tại", "Tồn tối thiểu", "Tồn tối đa", "Mô tả", "Ngày tạo");

        private ProductExcelServiceExtension() {
        }

        public static List<Product> getProducts(ProductRepository productRepository, UUID shopId,
                TableFilterRequest request) {
            Specification<Product> filter = SpecificationBuilder.build(request, ProductFilterConfig.CONFIG);
            Specification<Product> specification = filter
                    .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
            checkCount(productRepository.count(specification));

            List<Product> products = productRepository.findAll(specification,
                    SpecificationBuilder.toPageable(request, ProductFilterConfig.CONFIG).getSort());
            Set<UUID> rootIds = products.stream()
                    .filter(product -> product.getParent() == null)
                    .map(Product::getId)
                    .collect(Collectors.toSet());
            List<Product> sortedProducts = sortByRoot(products, rootIds, getVariants(productRepository, rootIds));
            checkCount(sortedProducts.size());
            return sortedProducts;
        }

        public static void checkCount(long count) {
            if (count == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_EXPORT_EMPTY);
            }
            if (count > MAX_EXPORT_ROWS) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.EXCEL_EXPORT_TOO_MANY_ROWS);
            }
        }

        public static Map<UUID, List<Product>> getVariants(ProductRepository productRepository, Set<UUID> rootIds) {
            if (rootIds.isEmpty()) {
                return Map.of();
            }
            Specification<Product> specification = (root, query, cb) -> root.get("parent").get("id").in(rootIds);
            return productRepository.findAll(specification, Sort.by("createdAt", "id")).stream()
                    .collect(Collectors.groupingBy(product -> product.getParent().getId()));
        }

        public static List<Product> sortByRoot(List<Product> products, Set<UUID> rootIds,
                Map<UUID, List<Product>> variants) {
            Set<Product> result = new LinkedHashSet<>();
            for (Product product : products) {
                if (product.getParent() == null) {
                    result.add(product);
                    result.addAll(variants.getOrDefault(product.getId(), List.of()));
                } else if (!rootIds.contains(product.getParent().getId())) {
                    result.add(product);
                }
            }
            return new ArrayList<>(result);
        }

        public static ExcelSheet toSheet(List<Product> products, Map<UUID, String> attributes,
                Map<UUID, Long> stocks) {
            return new ExcelSheet("Sản phẩm", HEADERS, products.stream()
                    .map(product -> toRow(product, attributes.get(product.getId()),
                            stocks.getOrDefault(product.getId(), 0L)))
                    .toList());
        }

        public static String toCellText(String text) {
            return text == null || text.length() <= MAX_CELL_SIZE ? text : text.substring(0, MAX_CELL_SIZE);
        }

        public static List<Object> toRow(Product product, String attributes, long stock) {
            return Arrays.asList(
                    product.getCode(),
                    product.getName(),
                    product.getParent() == null ? null : product.getParent().getCode(),
                    toCellText(attributes),
                    product.getProductCategory() == null ? null : product.getProductCategory().getName(),
                    product.getUnit() == null ? null : product.getUnit().getName(),
                    product.getSalePrice(),
                    product.getCostPrice(),
                    product.getHasStock() ? ExcelService.YES : ExcelService.NO,
                    product.getValidateStock() ? ExcelService.YES : ExcelService.NO,
                    product.getHasStock() ? stock : null,
                    product.getMinStock(),
                    product.getMaxStock(),
                    toCellText(product.getDescription()),
                    DATE_TIME_FORMAT.format(product.getCreatedAt().atZoneSameInstant(SpecificationBuilder.VN_ZONE)));
        }
    }
}
