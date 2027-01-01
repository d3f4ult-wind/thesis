package com.thesis.backend.service.sale;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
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

import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderIdsRequest;
import com.thesis.backend.dto.sale.request.SaleOrderProductRequest;
import com.thesis.backend.dto.sale.request.SaleOrderSearchRequest;
import com.thesis.backend.dto.sale.request.SaleOrderUpdateRequest;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.entity.customer.Customer;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.sale.SaleOrderProduct;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.sale.SaleOrderMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.customer.CustomerRepository;
import com.thesis.backend.repository.money.MoneyRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.sale.SaleOrderProductRepository;
import com.thesis.backend.repository.sale.SaleOrderRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.customer.CustomerService.CustomerServiceExtension;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.money.MoneyService.MoneyServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SaleOrderService {
    private static final String CODE_PREFIX = "DH";

    private final SaleOrderRepository _saleOrderRepository;
    private final SaleOrderProductRepository _saleOrderProductRepository;
    private final ProductRepository _productRepository;
    private final StockRepository _stockRepository;
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final CustomerRepository _customerRepository;
    private final MoneyRepository _moneyRepository;
    private final SaleOrderMapper _saleOrderMapper;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<SaleOrderResponse> search(UserHeader user, UUID shopId, SaleOrderSearchRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Specification<SaleOrder> filter = SpecificationBuilder.build(request, SaleOrderFilterConfig.CONFIG);
        Specification<SaleOrder> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId))
                .and(SaleOrderServiceExtension.hasProduct(request.getProductKeyword()));
        Pageable pageable = SpecificationBuilder.toPageable(request, SaleOrderFilterConfig.CONFIG);
        Page<SaleOrder> page = _saleOrderRepository.findAll(specification, pageable);
        Map<UUID, List<SaleOrderProduct>> products = SaleOrderServiceExtension.getProductsByOrder(
                _saleOrderProductRepository, page.getContent().stream().map(SaleOrder::getId).toList());
        return PagedResponse.of(page, orders -> orders.stream()
                .map(order -> _saleOrderMapper.toResponse(order, products.getOrDefault(order.getId(), List.of())))
                .toList());
    }

    @Transactional(readOnly = true)
    public SaleOrderResponse get(UserHeader user, UUID shopId, UUID saleOrderId) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        SaleOrder order = _saleOrderRepository.findByIdAndShopId(saleOrderId, shopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        ErrorMessage.SALE_ORDER_NOT_FOUND));
        return _saleOrderMapper.toResponse(order,
                _saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(List.of(saleOrderId)));
    }

    @Transactional
    public SaleOrderResponse create(UserHeader user, UUID shopId, SaleOrderCreateRequest request) {
        Shop shop = ShopServiceExtension.getShopByRoles(_shopRepository, user, shopId, ERole.SALE);

        ESaleOrderStatus status = request.getStatus() == null ? ESaleOrderStatus.PENDING : request.getStatus();
        if (status == ESaleOrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_INVALID_STATUS);
        }
        SaleOrderServiceExtension.checkCreatedAt(request.getCreatedAt());

        String code = _codeService.generate(SaleOrder.class, shopId, CODE_PREFIX, 1).getFirst();
        Map<UUID, Product> products = SaleOrderServiceExtension.lockProducts(_productRepository,
                _saleOrderProductRepository, _stockRepository, shopId, List.of(), request.getProducts());

        SaleOrder order = SaleOrder.builder()
                .shop(shop)
                .account(_accountRepository.getReferenceById(UUID.fromString(user.getId())))
                .customer(SaleOrderServiceExtension.getCustomer(_customerRepository, shopId,
                        request.getCustomerId()))
                .code(code)
                .status(status)
                .discount(request.getDiscount() == null ? 0L : request.getDiscount())
                .note(SaleOrderServiceExtension.normalizeNote(request.getNote()))
                .createdAt(request.getCreatedAt() == null ? OffsetDateTime.now() : request.getCreatedAt())
                .build();
        List<SaleOrderProduct> orderProducts = SaleOrderServiceExtension.toProducts(order, List.of(), products,
                request.getProducts());
        long amount = SaleOrderServiceExtension.getAmount(order, orderProducts);
        order.setPaidAmount(request.getPaidAmount() == null ? amount : request.getPaidAmount());
        order.setDebtAmount(SaleOrderServiceExtension.getDebtAmount(order, amount, request.getDebtAmount()));

        _saleOrderRepository.save(order);
        _saleOrderProductRepository.saveAll(orderProducts);
        _actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, ActionMessage.CREATE,
                SaleOrderServiceExtension.toHistoryInfo(order, orderProducts));

        if (status == ESaleOrderStatus.PAID) {
            StockServiceExtension.replaceSaleOrderStocks(_stockRepository, _accountRepository,
                    _actionHistoryService, user, shop, List.of(order), orderProducts, products, true);
            MoneyServiceExtension.replaceSaleOrderMoneys(_moneyRepository, _accountRepository, user, shop,
                    List.of(order));
        }

        return _saleOrderMapper.toResponse(order, orderProducts);
    }

    @Transactional
    public SaleOrderResponse update(UserHeader user, UUID shopId, UUID saleOrderId, SaleOrderUpdateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        SaleOrder order = SaleOrderServiceExtension.getOrdersForUpdate(_saleOrderRepository, shopId,
                Set.of(saleOrderId)).getFirst();
        if (order.getStatus() == ESaleOrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_CANCELLED);
        }
        SaleOrderServiceExtension.checkCreatedAt(request.getCreatedAt());

        Map<UUID, Product> products = SaleOrderServiceExtension.lockProducts(_productRepository,
                _saleOrderProductRepository, _stockRepository, shopId, Set.of(saleOrderId),
                request.getProducts() == null ? List.of() : request.getProducts());
        List<SaleOrderProduct> oldProducts = _saleOrderProductRepository
                .findBySaleOrderIdInOrderBySortOrder(List.of(saleOrderId));
        String oldInfo = SaleOrderServiceExtension.toHistoryInfo(order, oldProducts);

        List<SaleOrderProduct> newProducts = request.getProducts() == null
                ? oldProducts
                : SaleOrderServiceExtension.toProducts(order, oldProducts, products, request.getProducts());
        if (request.getDiscount() != null) {
            order.setDiscount(request.getDiscount());
        }
        if (request.getPaidAmount() != null) {
            order.setPaidAmount(request.getPaidAmount());
        }
        if (request.getCustomerId() != null) {
            order.setCustomer(SaleOrderServiceExtension.getCustomer(_customerRepository, shopId,
                    request.getCustomerId().orElse(null)));
        }
        if (request.getNote() != null) {
            order.setNote(SaleOrderServiceExtension.normalizeNote(request.getNote()));
        }
        if (request.getCreatedAt() != null) {
            order.setCreatedAt(request.getCreatedAt());
        }
        long amount = SaleOrderServiceExtension.getAmount(order, newProducts);
        order.setDebtAmount(SaleOrderServiceExtension.getDebtAmount(order, amount, request.getDebtAmount()));

        String newInfo = SaleOrderServiceExtension.toHistoryInfo(order, newProducts);
        if (oldInfo.equals(newInfo)) {
            return _saleOrderMapper.toResponse(order, newProducts);
        }

        order.setUpdatedAt(OffsetDateTime.now());
        _saleOrderProductRepository.deleteAll(oldProducts.stream()
                .filter(product -> !newProducts.contains(product))
                .toList());
        _saleOrderProductRepository.saveAll(newProducts);
        _saleOrderRepository.saveAndFlush(order);
        _actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, ActionMessage.UPDATE,
                ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));

        if (order.getStatus() == ESaleOrderStatus.PAID && request.getProducts() != null) {
            StockServiceExtension.replaceSaleOrderStocks(_stockRepository, _accountRepository,
                    _actionHistoryService, user, shop, List.of(order), newProducts, products, true);
        }
        MoneyServiceExtension.replaceSaleOrderMoneys(_moneyRepository, _accountRepository, user, shop,
                List.of(order));

        return _saleOrderMapper.toResponse(order, newProducts);
    }

    @Transactional
    public boolean confirmAll(UserHeader user, UUID shopId, SaleOrderIdsRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Set<UUID> ids = request.getIds();
        List<SaleOrder> orders = SaleOrderServiceExtension.getOrdersForUpdate(_saleOrderRepository, shopId, ids);
        if (orders.stream().anyMatch(order -> order.getStatus() != ESaleOrderStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_NOT_PENDING);
        }

        Map<UUID, Product> products = SaleOrderServiceExtension.lockProducts(_productRepository,
                _saleOrderProductRepository, _stockRepository, shopId, ids, List.of());
        List<SaleOrderProduct> orderProducts = _saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(ids);
        SaleOrderServiceExtension.changeStatus(_actionHistoryService, user, shop, orders, orderProducts,
                ESaleOrderStatus.PAID, ActionMessage.SALE_ORDER_CONFIRM);
        StockServiceExtension.replaceSaleOrderStocks(_stockRepository, _accountRepository, _actionHistoryService,
                user, shop, orders, orderProducts, products, true);
        MoneyServiceExtension.replaceSaleOrderMoneys(_moneyRepository, _accountRepository, user, shop, orders);

        return true;
    }

    @Transactional
    public boolean cancelAll(UserHeader user, UUID shopId, SaleOrderIdsRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Set<UUID> ids = request.getIds();
        List<SaleOrder> orders = SaleOrderServiceExtension.getOrdersForUpdate(_saleOrderRepository, shopId, ids);
        if (orders.stream().anyMatch(order -> order.getStatus() == ESaleOrderStatus.CANCELLED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_CANCELLED);
        }

        Map<UUID, Product> products = SaleOrderServiceExtension.lockProducts(_productRepository,
                _saleOrderProductRepository, _stockRepository, shopId, ids, List.of());
        SaleOrderServiceExtension.changeStatus(_actionHistoryService, user, shop, orders,
                _saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(ids), ESaleOrderStatus.CANCELLED,
                ActionMessage.SALE_ORDER_CANCEL);
        StockServiceExtension.replaceSaleOrderStocks(_stockRepository, _accountRepository, _actionHistoryService,
                user, shop, orders, List.of(), products, false);
        MoneyServiceExtension.replaceSaleOrderMoneys(_moneyRepository, _accountRepository, user, shop, orders);

        return true;
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID saleOrderId) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        SaleOrderServiceExtension.deleteAll(_saleOrderRepository, _saleOrderProductRepository, _productRepository,
                _stockRepository, _accountRepository, _actionHistoryService, user, shop, Set.of(saleOrderId));

        return true;
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, SaleOrderIdsRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        SaleOrderServiceExtension.deleteAll(_saleOrderRepository, _saleOrderProductRepository, _productRepository,
                _stockRepository, _accountRepository, _actionHistoryService, user, shop, request.getIds());

        return true;
    }

    public static class SaleOrderServiceExtension {
        private static final int MIN_CREATED_YEAR = 1;
        private static final int MAX_CREATED_YEAR = 9999;
        private static final DateTimeFormatter CREATED_AT_FORMAT = DateTimeFormatter
                .ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(SpecificationBuilder.VN_ZONE);

        private SaleOrderServiceExtension() {
        }

        public static Specification<SaleOrder> hasProduct(String keyword) {
            return (root, query, cb) -> {
                if (keyword == null || keyword.isBlank()) {
                    return cb.conjunction();
                }
                String pattern = SpecificationBuilder.toContainPattern(keyword);
                Subquery<UUID> orderIds = query.subquery(UUID.class);
                Root<SaleOrderProduct> product = orderIds.from(SaleOrderProduct.class);
                orderIds.select(product.get("saleOrder").get("id"))
                        .where(cb.or(
                                cb.like(cb.lower(product.get("productCode")), pattern,
                                        SpecificationBuilder.LIKE_ESCAPE),
                                cb.like(cb.lower(product.get("productName")), pattern,
                                        SpecificationBuilder.LIKE_ESCAPE)));
                return root.get("id").in(orderIds);
            };
        }

        public static Map<UUID, List<SaleOrderProduct>> getProductsByOrder(
                SaleOrderProductRepository saleOrderProductRepository, Collection<UUID> saleOrderIds) {
            return saleOrderIds.isEmpty()
                    ? Map.of()
                    : groupByOrder(saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(saleOrderIds));
        }

        public static Map<UUID, List<SaleOrderProduct>> groupByOrder(List<SaleOrderProduct> orderProducts) {
            return orderProducts.stream().collect(Collectors.groupingBy(product -> product.getSaleOrder().getId()));
        }

        public static List<SaleOrder> getOrdersForUpdate(SaleOrderRepository saleOrderRepository, UUID shopId,
                Set<UUID> ids) {
            List<SaleOrder> orders = saleOrderRepository.findAllForUpdate(ids, shopId);
            if (orders.size() != ids.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.SALE_ORDER_NOT_FOUND);
            }
            return orders;
        }

        public static Map<UUID, Product> lockProducts(ProductRepository productRepository,
                SaleOrderProductRepository saleOrderProductRepository, StockRepository stockRepository, UUID shopId,
                Collection<UUID> saleOrderIds, List<SaleOrderProductRequest> requests) {
            Set<UUID> productIds = new HashSet<>();
            if (!saleOrderIds.isEmpty()) {
                productIds.addAll(saleOrderProductRepository.findProductIds(saleOrderIds));
                productIds.addAll(stockRepository.findProductIdsBySaleOrderIds(saleOrderIds));
            }
            for (SaleOrderProductRequest request : requests) {
                if (request.getProductId() != null) {
                    productIds.add(request.getProductId());
                }
            }
            if (productIds.isEmpty()) {
                return Map.of();
            }
            return productRepository.findAllForUpdate(productIds, shopId).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));
        }

        public static List<SaleOrderProduct> toProducts(SaleOrder order, List<SaleOrderProduct> oldProducts,
                Map<UUID, Product> products, List<SaleOrderProductRequest> requests) {
            List<SaleOrderProduct> result = new ArrayList<>();
            for (SaleOrderProductRequest request : requests) {
                SaleOrderProduct orderProduct = findProduct(oldProducts, request);
                if (orderProduct == null) {
                    orderProduct = createProduct(order, products, request.getProductId());
                }
                UUID productId = getProductId(orderProduct);
                if (result.contains(orderProduct) || (productId != null
                        && result.stream().anyMatch(item -> productId.equals(getProductId(item))))) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.SALE_ORDER_PRODUCT_DUPLICATED);
                }
                orderProduct.setProductQuantity(request.getProductQuantity());
                orderProduct.setProductDiscount(
                        request.getProductDiscount() == null ? 0L : request.getProductDiscount());
                orderProduct.setSortOrder(result.size());
                result.add(orderProduct);
            }
            return result;
        }

        public static SaleOrderProduct findProduct(List<SaleOrderProduct> oldProducts,
                SaleOrderProductRequest request) {
            if (request.getId() != null) {
                return oldProducts.stream()
                        .filter(product -> product.getId().equals(request.getId()))
                        .findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                ErrorMessage.SALE_ORDER_PRODUCT_NOT_FOUND));
            }
            if (request.getProductId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_EMPTY_PRODUCT);
            }
            return oldProducts.stream()
                    .filter(product -> request.getProductId().equals(getProductId(product)))
                    .findFirst()
                    .orElse(null);
        }

        public static SaleOrderProduct createProduct(SaleOrder order, Map<UUID, Product> products, UUID productId) {
            Product product = products.get(productId);
            if (product == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.PRODUCT_NOT_FOUND);
            }
            return SaleOrderProduct.builder()
                    .saleOrder(order)
                    .product(product)
                    .productCode(product.getCode())
                    .productName(product.getName())
                    .productSalePrice(product.getSalePrice())
                    .productCostPrice(product.getCostPrice())
                    .build();
        }

        public static UUID getProductId(SaleOrderProduct orderProduct) {
            return orderProduct.getProduct() == null ? null : orderProduct.getProduct().getId();
        }

        public static void checkCreatedAt(OffsetDateTime createdAt) {
            if (createdAt == null) {
                return;
            }
            int year = createdAt.atZoneSameInstant(SpecificationBuilder.VN_ZONE).getYear();
            if (year < MIN_CREATED_YEAR || year > MAX_CREATED_YEAR) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        ErrorMessage.SALE_ORDER_INVALID_CREATED_AT);
            }
        }

        public static Customer getCustomer(CustomerRepository customerRepository, UUID shopId, UUID customerId) {
            return customerId == null
                    ? null
                    : CustomerServiceExtension.getCustomer(customerRepository, shopId, customerId);
        }

        public static long getDebtAmount(SaleOrder order, long amount, Long debtAmount) {
            if (order.getCustomer() == null) {
                return 0;
            }
            if (debtAmount != null) {
                return debtAmount;
            }
            try {
                return Math.subtractExact(amount, order.getPaidAmount());
            } catch (ArithmeticException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_TOO_LARGE);
            }
        }

        public static long getAmount(SaleOrder order, List<SaleOrderProduct> orderProducts) {
            try {
                long total = 0;
                for (SaleOrderProduct product : orderProducts) {
                    long price = Math.multiplyExact(product.getProductSalePrice(), product.getProductQuantity());
                    if (product.getProductDiscount() > price) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                ErrorMessage.SALE_ORDER_INVALID_PRODUCT_DISCOUNT);
                    }
                    total = Math.addExact(total, price - product.getProductDiscount());
                }
                long amount = Math.subtractExact(total, order.getDiscount());
                if (amount < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.SALE_ORDER_INVALID_DISCOUNT);
                }
                return amount;
            } catch (ArithmeticException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_TOO_LARGE);
            }
        }

        public static void changeStatus(ActionHistoryService actionHistoryService, UserHeader user, Shop shop,
                List<SaleOrder> orders, List<SaleOrderProduct> orderProducts, ESaleOrderStatus status,
                String action) {
            Map<UUID, List<SaleOrderProduct>> products = groupByOrder(orderProducts);
            for (SaleOrder order : orders) {
                order.setStatus(status);
                actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, action,
                        toHistoryInfo(order, products.getOrDefault(order.getId(), List.of())));
            }
        }

        public static void deleteAll(SaleOrderRepository saleOrderRepository,
                SaleOrderProductRepository saleOrderProductRepository, ProductRepository productRepository,
                StockRepository stockRepository, AccountRepository accountRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Shop shop, Set<UUID> ids) {
            List<SaleOrder> orders = getOrdersForUpdate(saleOrderRepository, shop.getId(), ids);
            Map<UUID, Product> products = lockProducts(productRepository, saleOrderProductRepository,
                    stockRepository, shop.getId(), ids, List.of());
            Map<UUID, List<SaleOrderProduct>> orderProducts = getProductsByOrder(saleOrderProductRepository, ids);
            for (SaleOrder order : orders) {
                actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, ActionMessage.DELETE,
                        toHistoryInfo(order, orderProducts.getOrDefault(order.getId(), List.of())));
            }
            StockServiceExtension.replaceSaleOrderStocks(stockRepository, accountRepository, actionHistoryService,
                    user, shop, orders, List.of(), products, false);
            saleOrderRepository.deleteAllDirectly(ids);
        }

        public static String normalizeNote(String note) {
            return note == null || note.isBlank() ? null : note.trim();
        }

        public static String toHistoryInfo(SaleOrder order, List<SaleOrderProduct> orderProducts) {
            List<String> lines = new ArrayList<>(List.of(
                    "Mã đơn: " + order.getCode(),
                    "Ngày tạo: " + CREATED_AT_FORMAT.format(order.getCreatedAt()),
                    "Trạng thái: " + order.getStatus().getComment(),
                    "Khách hàng: " + (order.getCustomer() == null ? ""
                            : order.getCustomer().getCode() + " " + order.getCustomer().getName()),
                    "Giảm giá đơn: " + order.getDiscount(),
                    "Khách trả: " + order.getPaidAmount(),
                    "Nợ: " + order.getDebtAmount(),
                    "Ghi chú: " + (order.getNote() == null ? "" : order.getNote()),
                    "Sản phẩm:"));
            for (SaleOrderProduct product : orderProducts) {
                lines.add("- " + product.getProductCode() + " " + product.getProductName()
                        + ", giá: " + product.getProductSalePrice()
                        + ", số lượng: " + product.getProductQuantity()
                        + ", giảm giá: " + product.getProductDiscount());
            }
            return String.join("\n", lines);
        }
    }
}
