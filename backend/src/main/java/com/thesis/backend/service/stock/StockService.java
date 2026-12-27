package com.thesis.backend.service.stock;

import java.util.Collection;
import java.util.HashMap;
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

import com.thesis.backend.dto.stock.request.StockCreateRequest;
import com.thesis.backend.dto.stock.request.StockDeleteRequest;
import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.sale.SaleOrderProduct;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.stock.Stock;
import com.thesis.backend.mapper.stock.StockMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.product.ProductFilterConfig;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StockService {
    private final StockRepository _stockRepository;
    private final ProductRepository _productRepository;
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final StockMapper _stockMapper;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<StockResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Specification<Product> filter = SpecificationBuilder.build(request, ProductFilterConfig.CONFIG);
        Specification<Product> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, ProductFilterConfig.CONFIG);
        Page<Product> page = _productRepository.findAll(specification, pageable);
        Map<UUID, Long> stocks = StockServiceExtension.getCurrentStocks(_stockRepository,
                page.getContent().stream().map(Product::getId).toList());
        return PagedResponse.of(page, products -> products.stream()
                .map(product -> _stockMapper.toResponse(product, stocks.getOrDefault(product.getId(), 0L)))
                .toList());
    }

    @Transactional(readOnly = true)
    public PagedResponse<StockHistoryResponse> searchHistory(UserHeader user, UUID shopId,
            TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Specification<Stock> filter = SpecificationBuilder.build(request, StockFilterConfig.CONFIG);
        Specification<Stock> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, StockFilterConfig.CONFIG);
        Page<Stock> page = _stockRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _stockMapper::toHistoryResponses);
    }

    @Transactional
    public StockHistoryResponse importStock(UserHeader user, UUID shopId, StockCreateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return _stockMapper.toHistoryResponse(StockServiceExtension.create(_stockRepository, _productRepository,
                _accountRepository, _actionHistoryService, user, shop, request, request.getAmount(),
                ActionMessage.STOCK_IMPORT));
    }

    @Transactional
    public StockHistoryResponse exportStock(UserHeader user, UUID shopId, StockCreateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return _stockMapper.toHistoryResponse(StockServiceExtension.create(_stockRepository, _productRepository,
                _accountRepository, _actionHistoryService, user, shop, request, -request.getAmount(),
                ActionMessage.STOCK_EXPORT));
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID stockId) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        StockServiceExtension.deleteAll(_stockRepository, _productRepository, _actionHistoryService, user, shop,
                Set.of(stockId));

        return true;
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, StockDeleteRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        StockServiceExtension.deleteAll(_stockRepository, _productRepository, _actionHistoryService, user, shop,
                request.getIds());

        return true;
    }

    public static class StockServiceExtension {
        private StockServiceExtension() {
        }

        public static void deleteAll(StockRepository stockRepository, ProductRepository productRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Shop shop, Set<UUID> ids) {
            List<Stock> stocks = stockRepository.findByIdInAndShopIdOrderByCreatedAt(ids, shop.getId());
            if (stocks.stream().anyMatch(stock -> stock.getSaleOrder() != null)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.STOCK_BELONGS_TO_SALE_ORDER);
            }
            Set<UUID> productIds = stocks.stream().map(stock -> stock.getProduct().getId())
                    .collect(Collectors.toSet());
            Map<UUID, Product> products = productRepository.findAllForUpdate(productIds, shop.getId()).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));
            Map<UUID, Long> currentStocks = new HashMap<>(getCurrentStocks(stockRepository, productIds));
            if (stocks.size() != ids.size() || stockRepository.deleteAllDirectly(ids) != ids.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.STOCK_NOT_FOUND);
            }

            createDeleteHistories(actionHistoryService, user, shop, stocks, products, currentStocks);
        }

        public static void createDeleteHistories(ActionHistoryService actionHistoryService, UserHeader user,
                Shop shop, List<Stock> stocks, Map<UUID, Product> products, Map<UUID, Long> currentStocks) {
            for (Stock stock : stocks) {
                Product product = products.get(stock.getProduct().getId());
                long currentStock = currentStocks.get(product.getId());
                long newStock = currentStock - stock.getAmount();
                currentStocks.put(product.getId(), newStock);
                actionHistoryService.create(user, shop, ETypeReference.STOCK, ActionMessage.STOCK_DELETE,
                        toHistoryInfo(product, stock, currentStock, newStock));
            }
        }

        public static void replaceSaleOrderStocks(StockRepository stockRepository,
                AccountRepository accountRepository, ActionHistoryService actionHistoryService, UserHeader user,
                Shop shop, List<SaleOrder> orders, List<SaleOrderProduct> orderProducts,
                Map<UUID, Product> products, boolean isValidated) {
            Map<UUID, Long> oldStocks = getCurrentStocks(stockRepository, products.keySet());
            Map<UUID, Long> currentStocks = new HashMap<>(oldStocks);

            List<Stock> stocks = stockRepository
                    .findBySaleOrderIdInOrderByCreatedAt(orders.stream().map(SaleOrder::getId).toList());
            if (!stocks.isEmpty()) {
                stockRepository.deleteAllDirectly(stocks.stream().map(Stock::getId).toList());
                createDeleteHistories(actionHistoryService, user, shop, stocks, products, currentStocks);
            }

            for (SaleOrderProduct orderProduct : orderProducts) {
                Product product = orderProduct.getProduct() == null
                        ? null
                        : products.get(orderProduct.getProduct().getId());
                if (product == null || !product.getHasStock()) {
                    continue;
                }
                long currentStock = currentStocks.getOrDefault(product.getId(), 0L);
                long newStock = currentStock - orderProduct.getProductQuantity();
                currentStocks.put(product.getId(), newStock);
                SaleOrder order = orderProduct.getSaleOrder();
                saveDirectly(stockRepository, accountRepository, actionHistoryService, user, product, order,
                        currentStock, newStock, ActionMessage.SALE_ORDER_STOCK_NOTE + order.getCode(),
                        ActionMessage.STOCK_EXPORT);
            }

            if (isValidated) {
                currentStocks.forEach((productId, newStock) -> {
                    long oldStock = oldStocks.getOrDefault(productId, 0L);
                    applyChange(products.get(productId), oldStock, newStock - oldStock);
                });
            }
        }

        public static Stock create(StockRepository stockRepository, ProductRepository productRepository,
                AccountRepository accountRepository, ActionHistoryService actionHistoryService, UserHeader user,
                Shop shop, StockCreateRequest request, long amount, String action) {
            Product product = getProductForUpdate(productRepository, shop.getId(), request.getProductId());
            if (!product.getHasStock()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STOCK_DISABLED);
            }

            return save(stockRepository, accountRepository, actionHistoryService, user, product,
                    getCurrentStock(stockRepository, product.getId()), amount, request.getNote(), action);
        }

        public static void createInitial(StockRepository stockRepository, AccountRepository accountRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Product product, Long amount) {
            if (amount == null || amount == 0) {
                return;
            }
            if (!product.getHasStock()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STOCK_DISABLED);
            }

            save(stockRepository, accountRepository, actionHistoryService, user, product, 0, amount,
                    ActionMessage.STOCK_INITIAL_NOTE,
                    amount > 0 ? ActionMessage.STOCK_IMPORT : ActionMessage.STOCK_EXPORT);
        }

        public static Stock save(StockRepository stockRepository, AccountRepository accountRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Product product, long currentStock,
                long amount, String note, String action) {
            long newStock = applyChange(product, currentStock, amount);

            return saveDirectly(stockRepository, accountRepository, actionHistoryService, user, product, null,
                    currentStock, newStock, note, action);
        }

        public static Stock saveDirectly(StockRepository stockRepository, AccountRepository accountRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Product product, SaleOrder order,
                long currentStock, long newStock, String note, String action) {
            Stock stock = stockRepository.save(Stock.builder()
                    .shop(product.getShop())
                    .product(product)
                    .account(accountRepository.getReferenceById(UUID.fromString(user.getId())))
                    .saleOrder(order)
                    .amount(newStock - currentStock)
                    .note(note == null || note.isBlank() ? null : note.trim())
                    .build());
            actionHistoryService.create(user, product.getShop(), ETypeReference.STOCK, action,
                    toHistoryInfo(product, stock, currentStock, newStock));

            return stock;
        }

        public static Product getProductForUpdate(ProductRepository productRepository, UUID shopId, UUID productId) {
            return productRepository.findForUpdate(productId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_NOT_FOUND));
        }

        public static long applyChange(Product product, long currentStock, long amount) {
            long newStock = currentStock + amount;
            if (!product.getHasStock() || !product.getValidateStock()) {
                return newStock;
            }
            if (amount < 0 && product.getMinStock() != null && newStock < product.getMinStock()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.STOCK_BELOW_MIN);
            }
            if (amount > 0 && product.getMaxStock() != null && newStock > product.getMaxStock()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.STOCK_ABOVE_MAX);
            }
            return newStock;
        }

        public static long getCurrentStock(StockRepository stockRepository, UUID productId) {
            return getCurrentStocks(stockRepository, List.of(productId)).getOrDefault(productId, 0L);
        }

        public static Map<UUID, Long> getCurrentStocks(StockRepository stockRepository, Collection<UUID> productIds) {
            if (productIds.isEmpty()) {
                return Map.of();
            }
            return stockRepository.sumByProductIds(productIds).stream()
                    .collect(Collectors.toMap(StockRepository.ProductStock::getProductId,
                            StockRepository.ProductStock::getStock));
        }

        public static String toHistoryInfo(Product product, Stock stock, long oldStock, long newStock) {
            return String.join("\n",
                    "Mã sản phẩm: " + product.getCode(),
                    "Tên sản phẩm: " + product.getName(),
                    "Số lượng phiếu: " + stock.getAmount(),
                    "Tồn trước: " + oldStock,
                    "Tồn sau: " + newStock,
                    "Ghi chú: " + (stock.getNote() == null ? "" : stock.getNote()));
        }
    }
}
