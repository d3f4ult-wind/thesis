package com.thesis.backend.service.stock;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.stock.request.StockAdjustRequest;
import com.thesis.backend.dto.stock.request.StockSearchRequest;
import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.stock.Stock;
import com.thesis.backend.entity.stock.StockReceipt;
import com.thesis.backend.mapper.stock.StockMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.product.ProductFilterConfig;
import com.thesis.backend.service.product.ProductService.ProductServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EStockType;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;
import com.thesis.backend.shared.util.Money;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;

/**
 * KHO: xem tồn, xem sổ kho, kiểm kê. Nhập hàng nằm ở StockReceiptService.
 *
 * Luật quan trọng nhất: tồn kho chỉ thay đổi qua MỘT cửa là StockServiceExtension.record(...), và mỗi lần đổi
 * là thêm đúng một dòng vào sổ kho. Không có hàm nào sửa hay xoá dòng cũ. Nhờ vậy tồn là bao nhiêu cũng giải thích được.
 */
@Service
@RequiredArgsConstructor
public class StockService {
    private final StockRepository _stockRepository;
    private final ProductRepository _productRepository;
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final StockMapper _stockMapper;
    private final ActionHistoryService _actionHistoryService;

    /** Danh sách tồn kho hiện tại. Chủ và nhân viên đều xem được. */
    @Transactional(readOnly = true)
    public PagedResponse<StockResponse> search(UserHeader user, UUID shopId, StockSearchRequest request) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        ProductServiceExtension.checkCostFilter(request, ShopServiceExtension.isManager(_shopRepository, user, shopId));

        Specification<Product> filter = SpecificationBuilder.build(request, ProductFilterConfig.CONFIG);
        Specification<Product> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId))
                .and(StockServiceExtension.isLowStock(request.isLowStockOnly()));
        Pageable pageable = SpecificationBuilder.toPageable(request, ProductFilterConfig.CONFIG);
        Page<Product> page = _productRepository.findAll(specification, pageable);
        Map<UUID, BigDecimal> stocks = StockServiceExtension.getCurrentStocks(_stockRepository,
                page.getContent().stream().map(Product::getId).toList());
        return PagedResponse.of(page, products -> products.stream()
                .map(product -> _stockMapper.toResponse(product,
                        stocks.getOrDefault(product.getId(), BigDecimal.ZERO)))
                .toList());
    }

    /** Sổ kho: vì sao tồn của món này là con số đó. Lọc được theo món, loại, ngày. */
    @Transactional(readOnly = true)
    public PagedResponse<StockHistoryResponse> searchHistory(UserHeader user, UUID shopId,
            TableFilterRequest request) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);

        Specification<Stock> filter = SpecificationBuilder.build(request, StockFilterConfig.CONFIG);
        Specification<Stock> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, StockFilterConfig.CONFIG);
        Page<Stock> page = _stockRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _stockMapper::toHistoryResponses);
    }

    /**
     * KIỂM KÊ một món: đếm trên kệ được bao nhiêu thì gõ bấy nhiêu, máy tự ghi số chênh. Chỉ chủ được làm.
     *
     * Ví dụ: máy ghi còn 5, đếm được 3 -> sổ kho thêm một dòng "Kiểm kê -2", tồn thành 3.
     * Đây cũng là cách sửa tồn âm sau khi "Vẫn bán", và sửa phiếu nhập gõ nhầm.
     *
     * @throws ResponseStatusException 409 khi tồn vừa thay đổi trong lúc đếm; 400 khi số đếm bằng đúng tồn
     */
    @Transactional
    public StockHistoryResponse adjust(UserHeader user, UUID shopId, StockAdjustRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        // Bước 1: khoá sản phẩm, rồi mới đọc tồn. Từ đây tới khi lưu xong không ai bán hay nhập món này được
        Product product = StockServiceExtension.getProductForUpdate(_productRepository, shopId,
                request.getProductId());
        StockServiceExtension.checkHasStock(product);
        BigDecimal currentStock = StockServiceExtension.getCurrentStock(_stockRepository, product.getId());

        // Bước 2: tồn lúc người ta đếm có còn đúng không? Ví dụ màn hình ghi 5, đếm được 5, nhưng vừa có người bán 1:
        // ghi "đếm được 5" lúc này là sai, vì trên kệ giờ chỉ còn 4
        if (currentStock.compareTo(request.getExpectedStock()) != 0) {
            ResponseStatusException exception = new ResponseStatusException(HttpStatus.CONFLICT,
                    ErrorMessage.STOCK_CHANGED);
            exception.getBody().setProperty("current_stock", currentStock);
            throw exception;
        }

        // Bước 3: số chênh = số đếm được - tồn trong máy
        BigDecimal amount = request.getActualStock().subtract(currentStock);
        if (amount.signum() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STOCK_NO_CHANGE);
        }
        String note = request.getNote() == null || request.getNote().isBlank()
                ? ActionMessage.STOCK_DEFAULT_ADJUST_NOTE
                : request.getNote().trim();
        Stock stock = StockServiceExtension.record(_stockRepository, _accountRepository, user, product, currentStock,
                amount, EStockType.ADJUST, null, null, note);
        _actionHistoryService.create(user, shop, ETypeReference.STOCK, product.getId(), ActionMessage.STOCK_ADJUST,
                String.join("\n",
                        "Sản phẩm: " + product.getName() + " (" + product.getCode() + ")",
                        "Tồn: " + Money.formatQuantity(currentStock) + " → "
                                + Money.formatQuantity(request.getActualStock()) + " " + product.getUnitName(),
                        "Ghi chú: " + note));

        return _stockMapper.toHistoryResponse(stock);
    }

    /** Các hàm phụ về kho, dùng chung cho bán hàng, nhập hàng, tạo sản phẩm và nhập Excel. */
    public static class StockServiceExtension {
        private StockServiceExtension() {
        }

        /**
         * CỬA DUY NHẤT để thay đổi tồn kho: ghi thêm một dòng vào sổ kho.
         *
         * Người gọi PHẢI khoá sản phẩm trước rồi mới đọc currentStock. Hàm này không tự khoá.
         *
         * Ví dụ: record(..., tồn 5, thay đổi -2, SALE, đơn DH000001, ...) -> thêm dòng "Bán hàng -2, còn 3".
         *
         * @param currentStock tồn ngay trước dòng này
         * @param amount       thay đổi: âm là trừ, dương là cộng
         * @param order        đơn hàng gây ra thay đổi, không có thì null
         * @param receipt      phiếu nhập gây ra thay đổi, không có thì null
         */
        public static Stock record(StockRepository stockRepository, AccountRepository accountRepository,
                UserHeader user, Product product, BigDecimal currentStock, BigDecimal amount, EStockType type,
                SaleOrder order, StockReceipt receipt, String note) {
            return stockRepository.save(Stock.builder()
                    .shop(product.getShop())
                    .product(product)
                    .account(accountRepository.getReferenceById(UUID.fromString(user.getId())))
                    .saleOrder(order)
                    .stockReceipt(receipt)
                    .type(type)
                    .amount(amount)
                    .balance(currentStock.add(amount))
                    .note(note)
                    .build());
        }

        /** Ghi tồn ban đầu cho sản phẩm vừa tạo. Không nhập tồn, hoặc nhập 0, thì không ghi dòng nào. */
        public static void createInitial(StockRepository stockRepository, AccountRepository accountRepository,
                UserHeader user, Product product, BigDecimal amount) {
            if (amount == null || amount.signum() == 0) {
                return;
            }
            checkHasStock(product);
            record(stockRepository, accountRepository, user, product, BigDecimal.ZERO, amount, EStockType.OPENING,
                    null, null, ActionMessage.STOCK_INITIAL_NOTE);
        }

        /**
         * Trả hàng của một đơn bị huỷ về kho: mỗi dòng đã trừ lúc bán thì thêm một dòng cộng lại đúng bằng đó.
         *
         * Không chặn món đã ngừng kinh doanh, vì hàng thật thì vẫn về kho.
         */
        public static void revertSaleOrder(StockRepository stockRepository, ProductRepository productRepository,
                AccountRepository accountRepository, UserHeader user, UUID shopId, SaleOrder order) {
            Map<UUID, BigDecimal> sold = stockRepository
                    .findBySaleOrderIdAndType(order.getId(), EStockType.SALE).stream()
                    .collect(Collectors.toMap(stock -> stock.getProduct().getId(), Stock::getAmount));
            if (sold.isEmpty()) {
                return;
            }
            Map<UUID, Product> products = lockProducts(productRepository, shopId, sold.keySet());
            Map<UUID, BigDecimal> stocks = getCurrentStocks(stockRepository, sold.keySet());
            sold.forEach((productId, amount) -> record(stockRepository, accountRepository, user,
                    products.get(productId), stocks.getOrDefault(productId, BigDecimal.ZERO),
                    // Lúc bán ghi -2, giờ đổi dấu thành +2
                    amount.negate(), EStockType.SALE_CANCEL, order, null,
                    ActionMessage.SALE_ORDER_CANCEL_NOTE + order.getCode()));
        }

        /**
         * Điều kiện "hết hoặc sắp hết": tồn (cộng sổ kho) nhỏ hơn hoặc bằng ngưỡng của chính món đó.
         *
         * Cú pháp: subquery là câu SELECT nằm trong câu SELECT khác, ở đây là
         * (SELECT SUM(amount) FROM stock WHERE product_id = sản phẩm đang xét).
         */
        public static Specification<Product> isLowStock(boolean isLowStockOnly) {
            return (root, query, cb) -> {
                if (!isLowStockOnly) {
                    // conjunction = điều kiện luôn đúng, tức là không lọc gì
                    return cb.conjunction();
                }
                Subquery<BigDecimal> stock = query.subquery(BigDecimal.class);
                Root<Stock> ledger = stock.from(Stock.class);
                stock.select(cb.coalesce(cb.sum(ledger.get("amount")), BigDecimal.ZERO))
                        .where(cb.equal(ledger.get("product"), root));
                return cb.and(cb.isTrue(root.get("hasStock")), cb.isTrue(root.get("isActive")),
                        cb.lessThanOrEqualTo(stock, root.get("minStock")));
            };
        }

        /** Khoá nhiều sản phẩm theo thứ tự id, để hai người cùng làm không chờ nhau mãi. */
        public static Map<UUID, Product> lockProducts(ProductRepository productRepository, UUID shopId,
                Set<UUID> productIds) {
            Map<UUID, Product> products = productRepository.findAllForUpdate(productIds, shopId).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));
            if (products.size() != productIds.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.PRODUCT_NOT_FOUND);
            }
            return products;
        }

        public static Product getProductForUpdate(ProductRepository productRepository, UUID shopId, UUID productId) {
            return productRepository.findForUpdate(productId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_NOT_FOUND));
        }

        /** @throws ResponseStatusException 400 khi món này tắt theo dõi tồn (ví dụ công lắp đặt) */
        public static void checkHasStock(Product product) {
            if (!product.getHasStock()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        ErrorMessage.STOCK_DISABLED + product.getName() + ".");
            }
        }

        public static BigDecimal getCurrentStock(StockRepository stockRepository, UUID productId) {
            return getCurrentStocks(stockRepository, List.of(productId)).getOrDefault(productId, BigDecimal.ZERO);
        }

        /** Tồn hiện tại = cộng hết các dòng sổ kho của từng món, tính trong một câu truy vấn. */
        public static Map<UUID, BigDecimal> getCurrentStocks(StockRepository stockRepository,
                Collection<UUID> productIds) {
            if (productIds.isEmpty()) {
                return Map.of();
            }
            return stockRepository.sumByProductIds(productIds).stream()
                    .collect(Collectors.toMap(StockRepository.ProductStock::getProductId,
                            StockRepository.ProductStock::getStock));
        }
    }
}
