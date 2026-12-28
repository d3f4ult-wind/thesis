package com.thesis.backend.service.stock;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.stock.request.StockReceiptCreateRequest;
import com.thesis.backend.dto.stock.request.StockReceiptProductRequest;
import com.thesis.backend.dto.stock.response.StockReceiptResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.stock.StockReceipt;
import com.thesis.backend.entity.stock.StockReceiptProduct;
import com.thesis.backend.entity.supplier.Supplier;
import com.thesis.backend.mapper.stock.StockMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockReceiptProductRepository;
import com.thesis.backend.repository.stock.StockReceiptRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.repository.supplier.SupplierRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.service.supplier.SupplierService.SupplierServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EStockType;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;
import com.thesis.backend.shared.util.Money;

import lombok.RequiredArgsConstructor;

/**
 * NHẬP HÀNG: nhà phân phối chở hàng tới thì lập một phiếu, ghi hết các món trên xe.
 *
 * Lưu phiếu xong thì: kho cộng thêm, và giá nhập của từng sản phẩm đổi theo giá lần này (trừ khi bỏ chọn ô đó).
 * Phiếu không sửa, không xoá. Gõ nhầm số lượng thì chủ kiểm kê lại món đó.
 */
@Service
@RequiredArgsConstructor
public class StockReceiptService {
    private static final String CODE_PREFIX = "PN";

    private final StockReceiptRepository _stockReceiptRepository;
    private final StockReceiptProductRepository _stockReceiptProductRepository;
    private final StockRepository _stockRepository;
    private final ProductRepository _productRepository;
    private final SupplierRepository _supplierRepository;
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final StockMapper _stockMapper;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;

    /** Lịch sử nhập hàng. Nhân viên xem được, nhưng chỉ thấy giá trên phiếu do chính mình lập. */
    @Transactional(readOnly = true)
    public PagedResponse<StockReceiptResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean isManager = ShopServiceExtension.isManager(_shopRepository, user, shopId);

        Specification<StockReceipt> filter = SpecificationBuilder.build(request, StockReceiptFilterConfig.CONFIG);
        Specification<StockReceipt> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, StockReceiptFilterConfig.CONFIG);
        Page<StockReceipt> page = _stockReceiptRepository.findAll(specification, pageable);
        Map<UUID, List<StockReceiptProduct>> products = _stockReceiptProductRepository
                .findByStockReceiptIdInOrderBySortOrder(page.getContent().stream().map(StockReceipt::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(product -> product.getStockReceipt().getId()));
        return PagedResponse.of(page, receipts -> receipts.stream()
                .map(receipt -> StockReceiptServiceExtension.toResponse(_stockMapper, user, receipt,
                        products.getOrDefault(receipt.getId(), List.of()), isManager))
                .toList());
    }

    /**
     * LƯU PHIẾU NHẬP: cộng kho và cập nhật giá nhập.
     *
     * Ví dụ: nhập 10 vòi sen giá 390.000 (giá nhập cũ 380.000) -> tồn +10, giá nhập của vòi sen thành 390.000.
     * Giá nhập là giá của lần GẦN NHẤT, không tính trung bình. Đơn đã bán trước đó vẫn giữ giá nhập cũ.
     *
     * @throws ResponseStatusException 409 món hoặc nhà phân phối đã ngừng, hoặc phiếu này đã lưu với nội dung khác
     */
    @Transactional
    public StockReceiptResponse create(UserHeader user, UUID shopId, StockReceiptCreateRequest request) {
        Shop shop = ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean isManager = ShopServiceExtension.isManager(_shopRepository, user, shopId);

        // Bước 1 và 2 giống lúc bán hàng: xin mã để xếp hàng, rồi xem phiếu này đã lưu chưa
        String code = _codeService.generate(StockReceipt.class, shopId, CODE_PREFIX, 1).getFirst();
        StockReceipt saved = _stockReceiptRepository
                .findByShopIdAndClientRequestId(shopId, request.getClientRequestId())
                .orElse(null);
        if (saved != null) {
            List<StockReceiptProduct> savedProducts = _stockReceiptProductRepository
                    .findByStockReceiptIdInOrderBySortOrder(List.of(saved.getId()));
            StockReceiptServiceExtension.checkSameReceipt(saved, savedProducts, request);
            return StockReceiptServiceExtension.toResponse(_stockMapper, user, saved, savedProducts, isManager);
        }

        // Bước 3: kiểm tra nhà phân phối, khoá sản phẩm rồi đọc tồn
        Supplier supplier = SupplierServiceExtension.resolveActive(_supplierRepository, shopId,
                request.getSupplierId());
        Map<UUID, Product> products = StockReceiptServiceExtension.lockProducts(_productRepository, shopId,
                request.getProducts());
        Map<UUID, BigDecimal> stocks = StockServiceExtension.getCurrentStocks(_stockRepository, products.keySet());

        // Bước 4: tính thành tiền từng dòng và tổng phiếu, lưu phiếu
        StockReceipt receipt = StockReceipt.builder()
                .shop(shop)
                .account(_accountRepository.getReferenceById(UUID.fromString(user.getId())))
                .supplier(supplier)
                .code(code)
                .note(request.getNote() == null || request.getNote().isBlank() ? null : request.getNote().trim())
                .clientRequestId(request.getClientRequestId())
                .build();
        List<StockReceiptProduct> receiptProducts = StockReceiptServiceExtension.toProducts(receipt, products,
                request.getProducts());
        receipt.setTotalAmount(Money.checkTotal(receiptProducts.stream()
                .map(product -> BigDecimal.valueOf(product.getLineTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        _stockReceiptRepository.save(receipt);
        _stockReceiptProductRepository.saveAll(receiptProducts);

        // Bước 5: mỗi món cộng kho một dòng, rồi đổi giá nhập của sản phẩm theo lần này
        for (StockReceiptProduct receiptProduct : receiptProducts) {
            Product product = receiptProduct.getProduct();
            StockServiceExtension.record(_stockRepository, _accountRepository, user, product,
                    stocks.getOrDefault(product.getId(), BigDecimal.ZERO), receiptProduct.getQuantity(),
                    EStockType.RECEIPT, null, receipt, ActionMessage.STOCK_RECEIPT + " " + receipt.getCode());
            if (request.isUpdateCostPrice()) {
                // product đang được JPA theo dõi, nên đổi giá trị ở đây là tự có câu UPDATE lúc kết thúc gói lệnh
                product.setCostPrice(receiptProduct.getCostPrice());
            }
        }
        _actionHistoryService.create(user, shop, ETypeReference.STOCK, receipt.getId(), ActionMessage.STOCK_RECEIPT,
                StockReceiptServiceExtension.toHistoryInfo(receipt, receiptProducts));

        return StockReceiptServiceExtension.toResponse(_stockMapper, user, receipt, receiptProducts, isManager);
    }

    /** Các hàm phụ của StockReceiptService. */
    public static class StockReceiptServiceExtension {
        private StockReceiptServiceExtension() {
        }

        /** Kiểm tra không ghi trùng món, khoá các món theo thứ tự id, và từ chối món đã ngừng hoặc không theo dõi tồn. */
        public static Map<UUID, Product> lockProducts(ProductRepository productRepository, UUID shopId,
                List<StockReceiptProductRequest> requests) {
            Set<UUID> productIds = new LinkedHashSet<>();
            for (StockReceiptProductRequest request : requests) {
                if (!productIds.add(request.getProductId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.STOCK_RECEIPT_PRODUCT_DUPLICATED);
                }
            }
            Map<UUID, Product> products = StockServiceExtension.lockProducts(productRepository, shopId, productIds);
            for (Product product : products.values()) {
                if (!product.getIsActive()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            ErrorMessage.PRODUCT_INACTIVE + product.getName() + ".");
                }
                StockServiceExtension.checkHasStock(product);
            }
            return products;
        }

        public static List<StockReceiptProduct> toProducts(StockReceipt receipt, Map<UUID, Product> products,
                List<StockReceiptProductRequest> requests) {
            List<StockReceiptProduct> result = new ArrayList<>();
            for (StockReceiptProductRequest request : requests) {
                Product product = products.get(request.getProductId());
                result.add(StockReceiptProduct.builder()
                        .stockReceipt(receipt)
                        .product(product)
                        .productCode(product.getCode())
                        .productName(product.getName())
                        .productUnitName(product.getUnitName())
                        .quantity(request.getQuantity())
                        .costPrice(request.getCostPrice())
                        .lineTotal(Money.lineTotal(request.getCostPrice(), request.getQuantity()))
                        .sortOrder(result.size())
                        .build());
            }
            return result;
        }

        /** Phiếu này đã lưu rồi: nội dung giống thì trả phiếu cũ, khác thì báo lỗi để người dùng tự quyết. */
        public static void checkSameReceipt(StockReceipt saved, List<StockReceiptProduct> savedProducts,
                StockReceiptCreateRequest request) {
            UUID savedSupplierId = saved.getSupplier() == null ? null : saved.getSupplier().getId();
            boolean isSame = Objects.equals(savedSupplierId, request.getSupplierId())
                    && savedProducts.size() == request.getProducts().size();
            for (int i = 0; isSame && i < savedProducts.size(); i++) {
                StockReceiptProduct old = savedProducts.get(i);
                StockReceiptProductRequest now = request.getProducts().get(i);
                isSame = old.getProduct().getId().equals(now.getProductId())
                        && old.getCostPrice().equals(now.getCostPrice())
                        && old.getQuantity().compareTo(now.getQuantity()) == 0;
            }
            if (!isSame) {
                ResponseStatusException exception = new ResponseStatusException(HttpStatus.CONFLICT,
                        ErrorMessage.STOCK_RECEIPT_ALREADY_SAVED + saved.getCode() + ".");
                // Gắn thêm mã phiếu để giao diện biết đây là lỗi "đã lưu rồi" và hỏi lại người dùng
                exception.getBody().setProperty("saved_receipt_code", saved.getCode());
                throw exception;
            }
        }

        /** Nhân viên xem phiếu của người khác thì không thấy giá nhập và tổng tiền. */
        public static StockReceiptResponse toResponse(StockMapper stockMapper, UserHeader user, StockReceipt receipt,
                List<StockReceiptProduct> receiptProducts, boolean isManager) {
            StockReceiptResponse response = stockMapper.toReceiptResponse(receipt, receiptProducts);
            if (!isManager && !receipt.getAccount().getId().toString().equals(user.getId())) {
                response.setTotalAmount(null);
                response.getProducts().forEach(product -> {
                    product.setCostPrice(null);
                    product.setLineTotal(null);
                });
            }
            return response;
        }

        public static String toHistoryInfo(StockReceipt receipt, List<StockReceiptProduct> receiptProducts) {
            List<String> lines = new ArrayList<>(List.of(
                    "Mã phiếu: " + receipt.getCode(),
                    "Nhà phân phối: " + (receipt.getSupplier() == null ? "không ghi" : receipt.getSupplier().getName()),
                    "Tổng tiền: " + Money.format(receipt.getTotalAmount())));
            for (StockReceiptProduct product : receiptProducts) {
                lines.add("- " + product.getProductName() + ": " + Money.formatQuantity(product.getQuantity()) + " "
                        + product.getProductUnitName() + ", giá nhập " + Money.format(product.getCostPrice()));
            }
            return String.join("\n", lines);
        }
    }
}
