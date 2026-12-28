package com.thesis.backend.service.sale;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

import com.thesis.backend.dto.sale.request.SaleOrderCancelRequest;
import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderPaymentRequest;
import com.thesis.backend.dto.sale.request.SaleOrderProductRequest;
import com.thesis.backend.dto.sale.request.SaleOrderSearchRequest;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.dto.sale.response.SaleOrderShortageResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.sale.SaleOrderProduct;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.sale.SaleOrderMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.sale.SaleOrderProductRepository;
import com.thesis.backend.repository.sale.SaleOrderRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.enums.EStockType;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.util.Money;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;

/**
 * BÁN HÀNG: lập đơn, tra đơn, thu nợ, huỷ đơn. Đây là phần quan trọng nhất vì dính cả tiền lẫn kho.
 *
 * Đơn đã lưu là chứng từ, nên ở đây KHÔNG có hàm sửa đơn và xoá đơn. Lập nhầm thì chủ huỷ rồi lập đơn mới.
 *
 * Cú pháp dùng trong file:
 *   @Transactional = mọi câu lệnh database trong hàm là MỘT gói. Lỗi ở bước nào thì cả gói bị huỷ, không có chuyện
 *   lưu được đơn mà kho chưa trừ. readOnly = true là gói chỉ đọc, chạy nhẹ hơn.
 *   @RequiredArgsConstructor (Lombok) = tự viết hàm khởi tạo nhận các biến final, Spring đưa đúng đối tượng vào.
 */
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
    private final SaleOrderMapper _saleOrderMapper;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;

    /**
     * Tra cứu đơn: theo từ khoá (mã đơn, tên khách, SĐT khách, ghi chú, người bán), khoảng ngày, trạng thái,
     * món hàng có trong đơn, hoặc chỉ đơn còn nợ.
     *
     * Ai dùng: chủ và nhân viên. Nhân viên không nhận được giá nhập (cột đó để null).
     */
    @Transactional(readOnly = true)
    public PagedResponse<SaleOrderResponse> search(UserHeader user, UUID shopId, SaleOrderSearchRequest request) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean canSeeCost = ShopServiceExtension.isManager(_shopRepository, user, shopId);

        // Specification = một điều kiện WHERE viết bằng Java. Nối nhiều điều kiện bằng .and(...)
        Specification<SaleOrder> filter = SpecificationBuilder.build(request, SaleOrderFilterConfig.CONFIG);
        Specification<SaleOrder> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId))
                .and(SaleOrderServiceExtension.hasProduct(request.getProductKeyword()))
                .and(SaleOrderServiceExtension.isUnpaid(request.isUnpaidOnly()));
        Pageable pageable = SpecificationBuilder.toPageable(request, SaleOrderFilterConfig.CONFIG);
        Page<SaleOrder> page = _saleOrderRepository.findAll(specification, pageable);

        // Lấy dòng hàng của cả trang trong MỘT câu truy vấn, không phải mỗi đơn một câu
        Map<UUID, List<SaleOrderProduct>> products = SaleOrderServiceExtension.getProductsByOrder(
                _saleOrderProductRepository, page.getContent().stream().map(SaleOrder::getId).toList());
        return PagedResponse.of(page, orders -> orders.stream()
                .map(order -> SaleOrderServiceExtension.toResponse(_saleOrderMapper, order,
                        products.getOrDefault(order.getId(), List.of()), canSeeCost))
                .toList());
    }

    /**
     * Xem một đơn. Trang in hoá đơn cũng dùng hàm này, nên số in ra luôn đúng số đã lưu.
     *
     * @throws ResponseStatusException 404 nếu đơn không có, hoặc là đơn của cửa hàng khác
     */
    @Transactional(readOnly = true)
    public SaleOrderResponse get(UserHeader user, UUID shopId, UUID saleOrderId) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);

        SaleOrder order = _saleOrderRepository.findByIdAndShopId(saleOrderId, shopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        ErrorMessage.SALE_ORDER_NOT_FOUND));
        return SaleOrderServiceExtension.toResponse(_saleOrderMapper, order,
                _saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(List.of(saleOrderId)),
                ShopServiceExtension.isManager(_shopRepository, user, shopId));
    }

    /**
     * LƯU ĐƠN: tính tiền, ghi khách trả bao nhiêu, trừ kho. Thứ tự các bước không được đảo.
     *
     * Ví dụ: 2 vòi sen, giá niêm yết 500.000 bớt còn 450.000, cộng 3 m² gạch 180.000, giảm cả đơn 50.000,
     * khách trả 1.000.000 -> tiền hàng 1.440.000, tổng đơn 1.390.000, còn nợ 390.000. Kho trừ 2 vòi và 3 m² gạch.
     *
     * @throws ResponseStatusException 409 khi có món thiếu hàng (kèm danh sách "shortages" để giao diện hỏi lại),
     *                                 hoặc khi mã giỏ này đã lưu thành đơn với nội dung khác
     */
    @Transactional
    public SaleOrderResponse create(UserHeader user, UUID shopId, SaleOrderCreateRequest request) {
        Shop shop = ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean canSeeCost = ShopServiceExtension.isManager(_shopRepository, user, shopId);

        // Bước 1: xin mã đơn. Bước này khoá luôn "sổ mã" của cửa hàng tới khi xong gói, nên hai lần bấm Lưu
        // cùng một lúc cũng phải xếp hàng: người sau chờ người trước xong mới chạy tiếp.
        String code = _codeService.generate(SaleOrder.class, shopId, CODE_PREFIX, 1).getFirst();

        // Bước 2: giỏ này đã lưu rồi thì trả lại đơn cũ, không ra đơn thứ hai. Phải làm SAU bước 1 mới chắc:
        // làm trước thì hai lần bấm cùng lúc đều thấy "chưa có" và cùng lưu.
        SaleOrder saved = _saleOrderRepository
                .findByShopIdAndClientRequestId(shopId, request.getClientRequestId())
                .orElse(null);
        if (saved != null) {
            List<SaleOrderProduct> savedProducts = _saleOrderProductRepository
                    .findBySaleOrderIdInOrderBySortOrder(List.of(saved.getId()));
            SaleOrderServiceExtension.checkSameOrder(saved, savedProducts, request);
            return SaleOrderServiceExtension.toResponse(_saleOrderMapper, saved, savedProducts, canSeeCost);
        }

        // Bước 3: KHOÁ các sản phẩm rồi mới đọc tồn. Ví dụ còn đúng 1 vòi sen, hai máy cùng bán: máy thứ hai phải chờ
        // máy thứ nhất trừ kho xong, lúc đó đọc tồn mới thấy số 0. Đọc trước rồi khoá sau thì cả hai đều thấy "còn 1".
        Map<UUID, Product> products = SaleOrderServiceExtension.lockProducts(_productRepository, shopId,
                request.getProducts());
        Map<UUID, BigDecimal> stocks = StockServiceExtension.getCurrentStocks(_stockRepository, products.keySet());

        // Bước 4: thiếu hàng thì dừng lại hỏi người bán, trừ khi họ đã xem và bấm "Vẫn bán"
        if (!request.isAllowNegativeStock()) {
            SaleOrderServiceExtension.checkStock(products, stocks, request.getProducts());
        }

        // Bước 5: tính tiền ở máy chủ. Không tin con số tổng nào do trình duyệt gửi lên
        SaleOrder order = SaleOrder.builder()
                .shop(shop)
                .account(_accountRepository.getReferenceById(UUID.fromString(user.getId())))
                .code(code)
                .clientRequestId(request.getClientRequestId())
                .customerName(SaleOrderServiceExtension.normalizeText(request.getCustomerName()))
                .customerPhone(SaleOrderServiceExtension.normalizeText(request.getCustomerPhone()))
                .paymentMethod(request.getPaymentMethod())
                .note(SaleOrderServiceExtension.normalizeText(request.getNote()))
                .build();
        List<SaleOrderProduct> orderProducts = SaleOrderServiceExtension.toProducts(order, products,
                request.getProducts());
        SaleOrderServiceExtension.applyMoney(order, orderProducts, request.getDiscount(), request.getPaidAmount());

        // Bước 6: lưu đơn, rồi mỗi món ghi một dòng trừ vào sổ kho. Cùng một gói nên có cả hai, hoặc không có gì
        _saleOrderRepository.save(order);
        _saleOrderProductRepository.saveAll(orderProducts);
        for (SaleOrderProduct orderProduct : orderProducts) {
            Product product = orderProduct.getProduct();
            if (product.getHasStock()) {
                StockServiceExtension.record(_stockRepository, _accountRepository, user, product,
                        stocks.getOrDefault(product.getId(), BigDecimal.ZERO),
                        orderProduct.getProductQuantity().negate(), EStockType.SALE, order, null,
                        ActionMessage.SALE_ORDER_STOCK_NOTE + order.getCode());
            }
        }

        // Bán hàng không ghi nhật ký thao tác: đơn đã có sẵn người bán và giờ bán. Ghi thêm thì nhật ký dài,
        // lúc cần tìm ai sửa tiền lại khó
        return SaleOrderServiceExtension.toResponse(_saleOrderMapper, order, orderProducts, canSeeCost);
    }

    /**
     * THU NỢ, hoặc chủ sửa lại số tiền đã trả khi ghi nhầm.
     *
     * Ví dụ: đơn 1.390.000 đã trả 1.000.000, khách đưa thêm 390.000 -> gửi tổng mới 1.390.000 và số cũ 1.000.000.
     *
     * Lý do nhân viên chỉ được thu THÊM: cho giảm nghĩa là xoá được số tiền đã thu, thiếu tiền không biết hỏi ai.
     *
     * @throws ResponseStatusException 409 đơn đã huỷ, hoặc số cũ không khớp (có người vừa thu trước);
     *                                 403 nhân viên sửa giảm; 400 trả quá tổng đơn, hoặc sửa giảm mà không ghi lý do
     */
    @Transactional
    public SaleOrderResponse updatePayment(UserHeader user, UUID shopId, UUID saleOrderId,
            SaleOrderPaymentRequest request) {
        Shop shop = ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean isManager = ShopServiceExtension.isManager(_shopRepository, user, shopId);

        // Khoá đơn trước rồi mới kiểm tra. Hai người cùng bấm thu thì người sau phải chờ, và sẽ thấy số mới
        SaleOrder order = SaleOrderServiceExtension.getOrderForUpdate(_saleOrderRepository, shopId, saleOrderId);
        if (order.getStatus() == ESaleOrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_CANCELLED);
        }

        long oldPaid = order.getPaidAmount();
        long newPaid = request.getPaidAmount();
        // Khoá chỉ bắt hai người đi lần lượt, không biết người sau đang nhìn số cũ. So số cũ mới bắt được
        if (oldPaid != request.getExpectedPaidAmount()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_PAID_CHANGED);
        }
        if (newPaid == oldPaid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_PAID_NOT_CHANGED);
        }
        if (newPaid > order.getTotalAmount()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT);
        }

        boolean isDecreased = newPaid < oldPaid;
        String reason = SaleOrderServiceExtension.normalizeText(request.getReason());
        if (isDecreased && !isManager) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    ErrorMessage.SALE_ORDER_PAID_DECREASE_FORBIDDEN);
        }
        if (isDecreased && reason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_PAID_DECREASE_REASON);
        }

        order.setPaidAmount(newPaid);
        _saleOrderRepository.saveAndFlush(order);
        _actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, order.getId(),
                isDecreased ? ActionMessage.SALE_ORDER_PAYMENT_DECREASE : ActionMessage.SALE_ORDER_PAYMENT,
                SaleOrderServiceExtension.toPaymentInfo(order, oldPaid, newPaid, reason));

        return SaleOrderServiceExtension.toResponse(_saleOrderMapper, order,
                _saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(List.of(saleOrderId)), isManager);
    }

    /**
     * HUỶ ĐƠN và trả hàng về kho. Chỉ chủ được làm.
     *
     * Đơn vẫn còn trong sổ với trạng thái "Đã hủy", không tính vào doanh thu nữa. Số tiền khách đã trả giữ nguyên
     * trên đơn để chủ biết còn phải trả lại khách bao nhiêu.
     *
     * @throws ResponseStatusException 409 nếu đơn đã huỷ trước đó (hai người cùng bấm thì chỉ một người thành công,
     *                                 kho không bị cộng hai lần)
     */
    @Transactional
    public SaleOrderResponse cancel(UserHeader user, UUID shopId, UUID saleOrderId, SaleOrderCancelRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        // Bước 1: khoá đơn RỒI mới xem đã huỷ chưa. Đảo thứ tự là hai người bấm cùng lúc sẽ hoàn kho hai lần
        SaleOrder order = SaleOrderServiceExtension.getOrderForUpdate(_saleOrderRepository, shopId, saleOrderId);
        if (order.getStatus() == ESaleOrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SALE_ORDER_CANCELLED);
        }

        // Bước 2: khoá các sản phẩm trong đơn, rồi cộng lại đúng số đã trừ lúc bán.
        // Đọc số đã trừ từ SỔ KHO chứ không đọc từ dòng đơn, vì có món lúc bán không theo dõi tồn (sổ không trừ thì
        // huỷ cũng không được cộng)
        List<SaleOrderProduct> orderProducts = _saleOrderProductRepository
                .findBySaleOrderIdInOrderBySortOrder(List.of(saleOrderId));
        StockServiceExtension.revertSaleOrder(_stockRepository, _productRepository, _accountRepository, user, shopId,
                order);

        // Bước 3: đổi trạng thái và ghi nhật ký
        order.setStatus(ESaleOrderStatus.CANCELLED);
        order.setCancelledAt(OffsetDateTime.now());
        order.setCancelReason(SaleOrderServiceExtension.normalizeText(request.getReason()));
        _saleOrderRepository.saveAndFlush(order);
        _actionHistoryService.create(user, shop, ETypeReference.SALE_ORDER, order.getId(),
                ActionMessage.SALE_ORDER_CANCEL, SaleOrderServiceExtension.toCancelInfo(order, orderProducts));

        return SaleOrderServiceExtension.toResponse(_saleOrderMapper, order, orderProducts, true);
    }

    /** Các hàm phụ của SaleOrderService. Để static và để riêng theo quy ước của dự án, service khác dùng lại được. */
    public static class SaleOrderServiceExtension {
        private SaleOrderServiceExtension() {
        }

        /** Điều kiện "đơn có ít nhất một dòng là món này". Để trống từ khoá thì không lọc. */
        public static Specification<SaleOrder> hasProduct(String keyword) {
            return (root, query, cb) -> {
                if (keyword == null || keyword.isBlank()) {
                    return cb.conjunction();
                }
                String pattern = SpecificationBuilder.toContainPattern(keyword);
                // Dùng câu con (subquery) thay vì nối bảng: đơn có 2 dòng cùng khớp vẫn chỉ hiện một lần
                Subquery<UUID> orderIds = query.subquery(UUID.class);
                Root<SaleOrderProduct> product = orderIds.from(SaleOrderProduct.class);
                orderIds.select(product.get("saleOrder").get("id"))
                        .where(cb.or(
                                SpecificationBuilder.likeText(cb, product.get("productCode"), pattern),
                                SpecificationBuilder.likeText(cb, product.get("productName"), pattern)));
                return root.get("id").in(orderIds);
            };
        }

        /** Điều kiện "đơn còn nợ": chưa huỷ và đã trả ít hơn tổng đơn. */
        public static Specification<SaleOrder> isUnpaid(boolean isUnpaidOnly) {
            return (root, query, cb) -> !isUnpaidOnly
                    ? cb.conjunction()
                    : cb.and(cb.equal(root.get("status"), ESaleOrderStatus.COMPLETED),
                            cb.lessThan(root.<Long>get("paidAmount"), root.<Long>get("totalAmount")));
        }

        public static Map<UUID, List<SaleOrderProduct>> getProductsByOrder(
                SaleOrderProductRepository saleOrderProductRepository, Collection<UUID> saleOrderIds) {
            return saleOrderIds.isEmpty()
                    ? Map.of()
                    : saleOrderProductRepository.findBySaleOrderIdInOrderBySortOrder(saleOrderIds).stream()
                            .collect(Collectors.groupingBy(product -> product.getSaleOrder().getId()));
        }

        /**
         * Lấy đơn và khoá lại (SELECT ... FOR UPDATE): tới khi gói hiện tại xong, không ai khác sửa được đơn này.
         */
        public static SaleOrder getOrderForUpdate(SaleOrderRepository saleOrderRepository, UUID shopId, UUID id) {
            return saleOrderRepository.findForUpdate(id, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.SALE_ORDER_NOT_FOUND));
        }

        /**
         * Khoá các sản phẩm có trong đơn. Câu truy vấn luôn khoá theo thứ tự id tăng dần.
         *
         * Lý do: máy A khoá Gạch rồi chờ Vòi, máy B khoá Vòi rồi chờ Gạch thì hai bên chờ nhau mãi (deadlock).
         * Ai cũng khoá theo cùng một thứ tự thì không bao giờ xảy ra.
         *
         * @throws ResponseStatusException 400 cùng một món ghi hai dòng, hoặc món đã ngừng kinh doanh; 404 không có món
         */
        public static Map<UUID, Product> lockProducts(ProductRepository productRepository, UUID shopId,
                List<SaleOrderProductRequest> requests) {
            Set<UUID> productIds = new HashSet<>();
            for (SaleOrderProductRequest request : requests) {
                // add trả về false khi id đã có sẵn, nghĩa là món này bị ghi hai dòng
                if (!productIds.add(request.getProductId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.SALE_ORDER_PRODUCT_DUPLICATED);
                }
            }
            Map<UUID, Product> products = productRepository.findAllForUpdate(productIds, shopId).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));
            if (products.size() != productIds.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.PRODUCT_NOT_FOUND);
            }
            for (Product product : products.values()) {
                if (!product.getIsActive()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            ErrorMessage.PRODUCT_INACTIVE + product.getName() + ".");
                }
            }
            return products;
        }

        /**
         * So số lượng muốn bán với tồn. Có món thiếu thì ném lỗi 409 kèm danh sách, giao diện đọc danh sách đó để hỏi
         * người bán: sửa đơn hay "Vẫn bán".
         *
         * Lý do có "Vẫn bán": hàng có thật trên kệ mà sổ ghi 0 (quên nhập phiếu). Không cho bán thì mất khách.
         */
        public static void checkStock(Map<UUID, Product> products, Map<UUID, BigDecimal> stocks,
                List<SaleOrderProductRequest> requests) {
            List<SaleOrderShortageResponse> shortages = new ArrayList<>();
            for (SaleOrderProductRequest request : requests) {
                Product product = products.get(request.getProductId());
                BigDecimal stock = stocks.getOrDefault(product.getId(), BigDecimal.ZERO);
                // compareTo < 0 nghĩa là tồn NHỎ HƠN số muốn bán. BigDecimal không so được bằng dấu <
                if (product.getHasStock() && stock.compareTo(request.getProductQuantity()) < 0) {
                    shortages.add(SaleOrderShortageResponse.builder()
                            .productId(product.getId())
                            .productName(product.getName())
                            .unitName(product.getUnitName())
                            .requested(request.getProductQuantity())
                            .stock(stock)
                            .build());
                }
            }
            if (!shortages.isEmpty()) {
                ResponseStatusException exception = new ResponseStatusException(HttpStatus.CONFLICT,
                        ErrorMessage.SALE_ORDER_NOT_ENOUGH_STOCK);
                // Gắn thêm dữ liệu vào câu trả lời lỗi. BaseController chép phần này sang JSON trả về
                exception.getBody().setProperty("shortages", shortages);
                throw exception;
            }
        }

        /** Tạo các dòng đơn, chụp lại tên, đơn vị và giá lúc bán. */
        public static List<SaleOrderProduct> toProducts(SaleOrder order, Map<UUID, Product> products,
                List<SaleOrderProductRequest> requests) {
            List<SaleOrderProduct> result = new ArrayList<>();
            for (SaleOrderProductRequest request : requests) {
                Product product = products.get(request.getProductId());
                result.add(SaleOrderProduct.builder()
                        .saleOrder(order)
                        .product(product)
                        .productCode(product.getCode())
                        .productName(product.getName())
                        .productUnitName(product.getUnitName())
                        .productSalePrice(product.getSalePrice())
                        .productCostPrice(product.getCostPrice())
                        .productUnitPrice(request.getProductUnitPrice())
                        .productQuantity(request.getProductQuantity())
                        .lineTotal(Money.lineTotal(request.getProductUnitPrice(), request.getProductQuantity()))
                        .sortOrder(result.size())
                        .build());
            }
            return result;
        }

        /**
         * Tính và kiểm tra tiền của đơn: tiền hàng = cộng các dòng, tổng đơn = tiền hàng - giảm giá.
         *
         * @throws ResponseStatusException 400 giảm quá tiền hàng, khách trả quá tổng đơn, hoặc số quá lớn
         */
        public static void applyMoney(SaleOrder order, List<SaleOrderProduct> orderProducts, Long discount,
                long paidAmount) {
            // Cộng bằng BigDecimal rồi mới đổi về long: cộng thẳng bằng long mà tràn số thì ra số âm, không báo lỗi
            long goodsTotal = Money.checkTotal(orderProducts.stream()
                    .map(product -> BigDecimal.valueOf(product.getLineTotal()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            long orderDiscount = discount == null ? 0L : discount;
            if (orderDiscount < 0 || orderDiscount > goodsTotal) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SALE_ORDER_INVALID_DISCOUNT);
            }
            long totalAmount = goodsTotal - orderDiscount;
            if (paidAmount < 0 || paidAmount > totalAmount) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        ErrorMessage.SALE_ORDER_INVALID_PAID_AMOUNT);
            }
            order.setGoodsTotal(goodsTotal);
            order.setDiscount(orderDiscount);
            order.setTotalAmount(totalAmount);
            order.setPaidAmount(paidAmount);
        }

        /**
         * Giỏ này đã lưu thành đơn rồi. Nội dung gửi lên có giống đơn đã lưu không?
         *
         * Giống: mạng chập chờn nên người bán bấm lại, trả đơn cũ là xong.
         * Khác: lần đầu đã lưu, người bán lại sửa giỏ rồi bấm nữa. Máy không đoán, báo lỗi kèm mã đơn cũ để người bán chọn.
         */
        public static void checkSameOrder(SaleOrder saved, List<SaleOrderProduct> savedProducts,
                SaleOrderCreateRequest request) {
            boolean isSame = saved.getStatus() == ESaleOrderStatus.COMPLETED
                    && savedProducts.size() == request.getProducts().size()
                    && saved.getDiscount() == (request.getDiscount() == null ? 0L : request.getDiscount())
                    // Long so bằng == là so địa chỉ ô nhớ, phải dùng equals mới so giá trị
                    && saved.getPaidAmount().equals(request.getPaidAmount())
                    && saved.getPaymentMethod() == request.getPaymentMethod()
                    && Objects.equals(saved.getCustomerName(), normalizeText(request.getCustomerName()))
                    && Objects.equals(saved.getCustomerPhone(), normalizeText(request.getCustomerPhone()))
                    && Objects.equals(saved.getNote(), normalizeText(request.getNote()));
            for (int i = 0; isSame && i < savedProducts.size(); i++) {
                SaleOrderProduct old = savedProducts.get(i);
                SaleOrderProductRequest now = request.getProducts().get(i);
                isSame = old.getProduct() != null
                        && old.getProduct().getId().equals(now.getProductId())
                        && old.getProductUnitPrice().equals(now.getProductUnitPrice())
                        // 2.5 và 2.50 là một số nhưng equals coi là khác, nên phải dùng compareTo
                        && old.getProductQuantity().compareTo(now.getProductQuantity()) == 0;
            }
            if (!isSame) {
                ResponseStatusException exception = new ResponseStatusException(HttpStatus.CONFLICT,
                        ErrorMessage.SALE_ORDER_ALREADY_SAVED + saved.getCode() + ".");
                exception.getBody().setProperty("saved_order_id", saved.getId());
                exception.getBody().setProperty("saved_order_code", saved.getCode());
                throw exception;
            }
        }

        /** Đổi sang dạng trả về. Nhân viên thì bỏ giá nhập ngay tại máy chủ, không phải chỉ ẩn trên màn hình. */
        public static SaleOrderResponse toResponse(SaleOrderMapper saleOrderMapper, SaleOrder order,
                List<SaleOrderProduct> orderProducts, boolean canSeeCost) {
            SaleOrderResponse response = saleOrderMapper.toResponse(order, orderProducts);
            if (!canSeeCost) {
                response.getProducts().forEach(product -> product.setProductCostPrice(null));
            }
            return response;
        }

        /** Bỏ khoảng trắng hai đầu; ô bỏ trống thì lưu null chứ không lưu chuỗi rỗng. */
        public static String normalizeText(String value) {
            return value == null || value.isBlank() ? null : value.trim();
        }

        public static String toPaymentInfo(SaleOrder order, long oldPaid, long newPaid, String reason) {
            List<String> lines = new ArrayList<>(List.of(
                    "Mã đơn: " + order.getCode(),
                    "Tổng đơn: " + Money.format(order.getTotalAmount()),
                    "Đã trả: " + Money.format(oldPaid) + " → " + Money.format(newPaid),
                    "Còn nợ: " + Money.format(order.getTotalAmount() - newPaid)));
            if (reason != null) {
                lines.add("Lý do: " + reason);
            }
            return String.join("\n", lines);
        }

        public static String toCancelInfo(SaleOrder order, List<SaleOrderProduct> orderProducts) {
            List<String> lines = new ArrayList<>(List.of(
                    "Mã đơn: " + order.getCode(),
                    "Tổng đơn: " + Money.format(order.getTotalAmount()),
                    "Khách đã trả: " + Money.format(order.getPaidAmount()),
                    "Lý do: " + (order.getCancelReason() == null ? "không ghi" : order.getCancelReason()),
                    "Trả về kho:"));
            for (SaleOrderProduct product : orderProducts) {
                lines.add("- " + product.getProductName() + ": " + Money.formatQuantity(product.getProductQuantity())
                        + " " + product.getProductUnitName());
            }
            return String.join("\n", lines);
        }
    }
}
