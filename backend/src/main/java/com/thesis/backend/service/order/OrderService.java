package com.thesis.backend.service.order;

import com.thesis.backend.dto.order.request.CreateOrderRequest;
import com.thesis.backend.dto.order.request.SalesRankBy;
import com.thesis.backend.dto.order.request.UpdatePaymentRequest;
import com.thesis.backend.dto.order.response.DailyCost;
import com.thesis.backend.dto.order.response.DailyRevenue;
import com.thesis.backend.dto.order.response.OrderResponse;
import com.thesis.backend.dto.order.response.OrderSummary;
import com.thesis.backend.dto.order.response.ProductSales;
import com.thesis.backend.dto.order.response.StockShortage;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.inventory.MovementType;
import com.thesis.backend.entity.order.OrderStatus;
import com.thesis.backend.entity.order.PaymentStatus;
import com.thesis.backend.entity.order.SalesOrder;
import com.thesis.backend.entity.order.SalesOrderItem;
import com.thesis.backend.entity.seller.Seller;
import com.thesis.backend.repository.order.SalesOrderRepository;
import com.thesis.backend.repository.seller.SellerRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.catalog.CatalogService;
import com.thesis.backend.service.inventory.StockLedger;
import com.thesis.backend.shared.constant.Limits;
import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.exception.InsufficientStockException;
import com.thesis.backend.shared.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NGHIỆP VỤ BÁN HÀNG – phần cốt lõi của đồ án.
 *
 * Luồng đơn hàng (quyết định D18):
 *   Tạo đơn (NHÁP – chỉ trên màn hình) -> Xác nhận đơn (hàm create) -> HOÀN THÀNH -> (CHỦ) Huỷ (hàm cancel)
 *
 * Nguyên tắc quan trọng nhất (D09): LƯU ĐƠN và TRỪ KHO nằm trong MỘT transaction.
 * Lỗi ở bất kỳ bước nào thì rollback toàn bộ -> không bao giờ có "đơn đã lưu mà kho chưa trừ" hay ngược lại.
 *
 * Theo D13: sản phẩm lấy và khoá qua CatalogService (module catalog), tồn kho đổi qua StockLedger (module kho).
 *
 * Ai gọi: OrderController (API /api/orders), ReportService (doanh thu theo ngày).
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    /** Định dạng ngày trong mã đơn: 29/11/2026 -> "261129". */
    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    /** Độ dài tối đa của ghi chú đơn (cột note VARCHAR(500)). */
    private static final int NOTE_MAX = 500;

    /** Loại chứng từ ghi vào sổ kho khi bán / huỷ. */
    private static final String REF_TYPE = "SALES_ORDER";

    private final SalesOrderRepository _orderRepository;
    private final CatalogService _catalogService;
    /** Đọc người bán (module seller). Ngoại lệ D13 có chủ đích: module rất nhỏ, chỉ đọc theo id. */
    private final SellerRepository _sellerRepository;
    private final StockLedger _stockLedger;
    /** Ghi lại ai thu tiền, ai sửa tiền, ai huỷ đơn (25/12/2026). */
    private final ActivityLogService _activityLog;

    /**
     * XÁC NHẬN ĐƠN: kiểm tra tồn -> tính tiền -> thanh toán -> lưu đơn -> trừ kho.
     *
     * Ví dụ: Mẹ (đang đăng nhập) bán 5 cây ống PPR (45.000đ) + 2 thùng gạch 60x60 (sửa giá 300.000đ), giảm 20.000đ,
     * khách cọc 200.000đ tiền mặt
     *   -> tiền hàng 225.000 + 600.000 = 825.000 ; tổng 805.000 ; PARTIAL, còn nợ 605.000
     *   -> mã đơn HD261129-00015 ; tồn ống PPR −5, gạch −2 ; sổ kho thêm 2 dòng SALE.
     *
     * Tại sao kiểm tra tồn SAU khi khoá? Nếu kiểm tra trước rồi mới khoá, trong khoảng giữa
     * người khác có thể đã bán mất món cuối cùng (xem ProductRepository.findAllByIdForUpdate).
     *
     * @param req      toàn bộ giỏ hàng + thông tin thanh toán
     * @param sellerId người bán = người bán gắn với tài khoản đang đăng nhập (D15); trường sellerId trong req bị bỏ qua
     * @return đơn vừa tạo (kèm món, số còn nợ)
     * @throws InsufficientStockException INSUFFICIENT_STOCK (409) – thiếu hàng và chưa xác nhận "vẫn bán"
     * @throws ApiException NO_SELLER (400) – tài khoản không gắn người bán; NOT_FOUND (người bán / sản phẩm);
     *                      INVALID_DISCOUNT, INVALID_PAYMENT (400)
     */
    // @Transactional: Spring tự mở giao dịch CSDL trước khi chạy hàm, tự COMMIT khi chạy xong.
    // Nếu hàm ném RuntimeException (ApiException là một loại RuntimeException) thì Spring ROLLBACK – huỷ mọi thay đổi.
    @Transactional
    public OrderResponse create(CreateOrderRequest req, Long sellerId) {
        // Bước 0 (25/12/2026): đơn này đã lưu ở lần bấm trước chưa? (mạng đứt sau khi máy chủ lưu xong -> người bán bấm lại)
        // Đã lưu -> trả lại đúng đơn đó, KHÔNG tạo đơn mới, KHÔNG trừ kho lần nữa.
        OrderResponse alreadySaved = findAlreadySaved(req);
        if (alreadySaved != null) {
            return alreadySaved;
        }

        // Bước 1: Người bán = người đang đăng nhập; phải đang hoạt động.
        // (ADMIN không có người bán – nhưng SecurityConfig đã chặn ADMIN gọi API bán hàng từ trước.)
        if (sellerId == null) {
            throw ApiException.badRequest("NO_SELLER", "Tài khoản này không gắn với người bán nào");
        }
        // .filter(Seller::isActive): nếu người bán đã nghỉ thì coi như không tìm thấy (Optional thành rỗng).
        Seller seller = _sellerRepository.findById(sellerId)
                .filter(Seller::isActive)
                .orElseThrow(() -> ApiException.notFound("Người bán", sellerId));

        // Bước 2: Gộp số lượng theo sản phẩm – một sản phẩm có thể nằm ở nhiều dòng trong giỏ.
        // Ví dụ giỏ có 2 dòng "ống PPR × 3" và "ống PPR × 2" -> cần kiểm tra tồn với tổng 5.
        // LinkedHashMap giữ đúng thứ tự thêm vào. merge(k, v, BigDecimal::add): chưa có k thì đặt v, có rồi thì cộng dồn.
        Map<Long, BigDecimal> qtyByProduct = new LinkedHashMap<>();
        for (CreateOrderRequest.Item i : req.items()) {
            qtyByProduct.merge(i.productId(), i.quantity(), BigDecimal::add);
        }

        // Bước 3: Khoá các sản phẩm (SELECT ... FOR UPDATE) qua module catalog. Id không tồn tại -> NOT_FOUND.
        // keySet(): tập các khoá (productId) của map.
        Map<Long, Product> products = _catalogService.lockProductsForUpdate(qtyByProduct.keySet());

        // Bước 4: Kiểm tra từng sản phẩm: còn kinh doanh không, đủ tồn không.
        List<StockShortage> shortages = new ArrayList<>();
        // entrySet(): duyệt từng cặp (khoá, giá trị) của map; e.getKey() = productId, e.getValue() = số lượng cần.
        for (Map.Entry<Long, BigDecimal> e : qtyByProduct.entrySet()) {
            Product p = products.get(e.getKey());
            if (!p.isActive()) {
                // Ví dụ: giỏ hàng mở từ sáng, trưa chủ ngừng kinh doanh món đó -> báo rõ tên món.
                throw ApiException.badRequest("PRODUCT_INACTIVE",
                        "Sản phẩm \"" + p.getName() + "\" đã ngừng kinh doanh. Bỏ khỏi đơn rồi xác nhận lại.");
            }
            if (p.getStockQty().compareTo(e.getValue()) < 0) {        // tồn < cần
                shortages.add(new StockShortage(p.getId(), p.getName(), e.getValue(), p.getStockQty()));
            }
        }

        // Bước 5: Thiếu hàng -> chặn, TRỪ KHI người bán đã xác nhận "vẫn bán"
        // (trường hợp sổ sách lệch: máy báo hết nhưng ngoài kho vẫn còn hàng). Khi đó tồn sẽ âm,
        // sửa lại sau bằng kiểm kê.
        // isEmpty(): danh sách rỗng hay không.
        if (!shortages.isEmpty() && !req.allowNegativeStock()) {
            throw new InsufficientStockException(shortages);
        }

        // Bước 6: Tạo phần đầu đơn.
        SalesOrder order = new SalesOrder();
        order.setOrderDate(LocalDateTime.now());
        order.setSeller(seller);
        order.setCustomerName(req.customerName());
        order.setCustomerPhone(req.customerPhone());
        order.setPaymentMethod(req.paymentMethod());
        order.setNote(req.note());
        order.setClientRequestId(req.clientRequestId());   // mã lần bấm lưu – dùng cho bước 0 của lần bấm sau

        // Bước 7: Tạo từng món + cộng dồn tiền hàng (theo đúng thứ tự dòng của giỏ, không gộp).
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CreateOrderRequest.Item i : req.items()) {
            Product p = products.get(i.productId());
            // Không gửi giá -> dùng giá niêm yết; có gửi -> giá đã sửa cho khách.
            BigDecimal unitPrice = i.unitPrice() != null ? Money.round(i.unitPrice()) : p.getSalePrice();

            SalesOrderItem item = new SalesOrderItem();
            item.setProduct(p);
            // Bản chụp thông tin lúc bán (D11).
            item.setProductName(p.getName());
            item.setUnit(p.getUnit());
            item.setQuantity(i.quantity());
            item.setListPrice(p.getSalePrice());
            item.setUnitPrice(unitPrice);
            item.setCostPrice(p.getCostPrice());
            item.setLineTotal(Money.round(unitPrice.multiply(i.quantity())));
            order.addItem(item);
            subtotal = subtotal.add(item.getLineTotal());
        }

        // Bước 8: Giảm giá trên tổng đơn – không được lớn hơn tiền hàng.
        // Chặn đơn quá lớn (gõ nhầm thêm vài số 0) – tránh tràn cột tiền trong CSDL.
        if (subtotal.compareTo(Limits.MAX_DOCUMENT_TOTAL) > 0) {
            throw ApiException.badRequest("ORDER_TOO_LARGE",
                    "Tổng tiền hàng quá lớn (" + Money.vnd(subtotal) + "). Kiểm tra lại số lượng / đơn giá.");
        }
        BigDecimal discount = Money.round(Money.nz(req.discountAmount()));
        if (discount.compareTo(subtotal) > 0) {
            throw ApiException.badRequest("INVALID_DISCOUNT", "Giảm giá không được lớn hơn tổng tiền hàng");
        }
        order.setSubtotal(subtotal);
        order.setDiscountAmount(discount);
        order.setTotalAmount(subtotal.subtract(discount));

        // Bước 9: THANH TOÁN. Không gửi paidAmount = trả đủ. Không cho trả nhiều hơn tổng.
        BigDecimal paid = req.paidAmount() == null ? order.getTotalAmount() : Money.round(req.paidAmount());
        if (paid.compareTo(order.getTotalAmount()) > 0) {
            throw ApiException.badRequest("INVALID_PAYMENT", "Số tiền đã trả lớn hơn tổng đơn");
        }
        order.applyPayment(paid);   // tự đặt PAID / PARTIAL / UNPAID

        // Bước 10: Lưu đơn (cascade lưu luôn các món). Sau save, order có id do MySQL tự tăng
        // -> sinh mã đơn, ví dụ "HD261129-00015" (%05d: đủ 5 chữ số, thêm 0 phía trước).
        _orderRepository.save(order);
        order.setCode(String.format("HD%s-%05d", order.getOrderDate().format(CODE_DATE), order.getId()));

        // Bước 11: Trừ kho + ghi sổ kho cho từng món. negate() = đổi dấu (5 -> -5).
        for (SalesOrderItem item : order.getItems()) {
            _stockLedger.record(item.getProduct(), MovementType.SALE, item.getQuantity().negate(),
                    REF_TYPE, order.getId(), order.getCode());
        }

        // Bước 12: Trả kết quả. Khi hàm kết thúc, Spring COMMIT: mã đơn và tồn mới được UPDATE tự động
        // (dirty checking – JPA tự phát hiện trường đã đổi trên đối tượng đang theo dõi).
        return OrderResponse.from(order);
    }

    /**
     * Tìm đơn đã lưu với cùng mã lần bấm lưu (dùng ở bước 0 của create).
     *
     * Ví dụ: lần 1 gửi mã "3f2a..." -> lưu đơn HD261225-00150 nhưng điện thoại mất mạng, không nhận được trả lời.
     *        Lần 2 gửi lại đúng mã "3f2a..." -> hàm này tìm thấy HD261225-00150 và trả về luôn.
     *
     * @return đơn đã lưu; null nếu đây là lần bấm đầu tiên (hoặc không gửi mã)
     * @throws ApiException 409 ORDER_ALREADY_SAVED nếu đơn đã lưu nhưng giỏ hàng gửi lên lần này KHÁC lần trước
     */
    private OrderResponse findAlreadySaved(CreateOrderRequest req) {
        if (req.clientRequestId() == null) {
            return null;
        }
        // Optional.orElse(null): có đơn thì lấy ra, không có thì trả null.
        SalesOrder saved = _orderRepository.findByClientRequestId(req.clientRequestId()).orElse(null);
        if (saved == null) {
            return null;
        }
        // Giỏ đã bị sửa sau lần bấm đầu (thêm món, đổi tiền…): trả lại đơn cũ là sai, vì màn hình sẽ báo "đã lưu"
        // trong khi phần vừa sửa không có trong đơn -> báo rõ để người bán tự quyết định.
        if (saved.getStatus() == OrderStatus.CANCELLED || !sameContent(saved, req)) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_ALREADY_SAVED",
                    "Lần bấm trước đơn đã được lưu rồi: " + saved.getCode() + ", " + saved.getItems().size()
                            + " món, tổng " + Money.vnd(saved.getTotalAmount())
                            + ". Phần bạn vừa sửa CHƯA được lưu.");
        }
        return OrderResponse.from(saved);
    }

    /**
     * Đơn đã lưu có giống hệt giỏ hàng gửi lên không: cùng số món, từng món cùng sản phẩm / số lượng / đơn giá,
     * cùng giảm giá và cùng số tiền khách trả.
     * Danh sách món trong CSDL xếp theo id (@OrderBy trong SalesOrder) = đúng thứ tự giỏ lúc lưu, nên so theo vị trí được.
     */
    private static boolean sameContent(SalesOrder saved, CreateOrderRequest req) {
        if (saved.getItems().size() != req.items().size()) {
            return false;
        }
        for (int k = 0; k < req.items().size(); k++) {
            SalesOrderItem a = saved.getItems().get(k);
            CreateOrderRequest.Item b = req.items().get(k);
            // BigDecimal phải so bằng compareTo: 2 và 2.00 bằng nhau về giá trị nhưng equals trả về false.
            if (!a.getProduct().getId().equals(b.productId()) || a.getQuantity().compareTo(b.quantity()) != 0) {
                return false;
            }
            if (b.unitPrice() != null && a.getUnitPrice().compareTo(Money.round(b.unitPrice())) != 0) {
                return false;
            }
        }
        // Không gửi paidAmount nghĩa là "trả đủ" -> so với tổng đơn.
        BigDecimal paid = req.paidAmount() == null ? saved.getTotalAmount() : Money.round(req.paidAmount());
        BigDecimal discount = Money.round(Money.nz(req.discountAmount()));
        return saved.getDiscountAmount().compareTo(discount) == 0 && saved.getPaidAmount().compareTo(paid) == 0;
    }

    /**
     * Chi tiết một đơn (kèm món).
     *
     * @throws ApiException NOT_FOUND
     */
    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(findWithItems(id));
    }

    /**
     * LỊCH SỬ ĐƠN: lọc theo khoảng ngày (bao gồm cả 2 đầu), người bán, trạng thái thanh toán, đơn còn nợ,
     * và sản phẩm (F18 – "khách hỏi lần trước mua bình nóng lạnh ngày nào, giá bao nhiêu").
     *
     * Ví dụ: search(1/11, 30/11, null, null, true, null) -> các đơn tháng 11 khách còn nợ.
     *        search(null, null, null, null, false, null) -> các đơn HÔM NAY.
     *        search(1/9, 30/11, null, null, false, 4L)   -> các đơn từ 1/9 đến 30/11 có bán sản phẩm id 4.
     *
     * @param from          ngày bắt đầu, null = hôm nay
     * @param to            ngày kết thúc, null = bằng ngày bắt đầu
     * @param sellerId      null = mọi người bán
     * @param paymentStatus null = mọi trạng thái
     * @param unpaidOnly    true = chỉ đơn còn nợ
     * @param productId     null = mọi đơn; có giá trị = chỉ đơn có bán sản phẩm này
     */
    @Transactional(readOnly = true)
    public List<OrderSummary> search(LocalDate from, LocalDate to, Long sellerId,
                                     PaymentStatus paymentStatus, boolean unpaidOnly, Long productId) {
        // Bước 1: Giá trị mặc định cho khoảng ngày + kiểm tra khoảng hợp lệ.
        LocalDate start = from != null ? from : LocalDate.now();
        LocalDate end = to != null ? to : start;
        if (end.isBefore(start)) {
            throw ApiException.badRequest("INVALID_RANGE", "Ngày kết thúc không được trước ngày bắt đầu");
        }
        // ChronoUnit.DAYS.between(a, b): số ngày từ a đến b.
        // Riêng "chỉ đơn còn nợ" thì KHÔNG giới hạn số ngày (25/12/2026): số đơn nợ ít, và nợ để càng lâu càng cần thấy.
        if (!unpaidOnly && ChronoUnit.DAYS.between(start, end) >= Limits.MAX_SEARCH_DAYS) {
            throw ApiException.badRequest("RANGE_TOO_LARGE",
                    "Chỉ tra tối đa " + Limits.MAX_SEARCH_DAYS + " ngày mỗi lần. Thu hẹp khoảng ngày lại.");
        }
        // Bước 2: Đổi ngày thành khoảng thời gian [0h ngày đầu, 0h ngày SAU ngày cuối) để lấy trọn ngày cuối.
        // atStartOfDay(): 0 giờ 00 của ngày đó; plusDays(1): cộng thêm 1 ngày.
        return _orderRepository.search(start.atStartOfDay(), end.plusDays(1).atStartOfDay(),
                        sellerId, paymentStatus, unpaidOnly, productId)
                .stream().map(OrderSummary::from).toList();
    }

    /**
     * THU NỢ / thu tiền còn lại sau khi đặt cọc.
     *
     * Ví dụ: đơn 805.000đ đã cọc 200.000đ; hôm nay khách trả hết -> paidAmount = 805.000 -> PAID.
     * (Tại sao gửi TỔNG đã trả chứ không gửi số trả thêm: xem UpdatePaymentRequest.)
     *
     * @param canDecrease true = người thao tác là CHỦ cửa hàng, được phép GIẢM số đã trả (sửa ghi nhầm)
     * @throws ApiException NOT_FOUND; ORDER_CANCELLED (400); INVALID_PAYMENT (400) trả quá tổng đơn;
     *                      CONCURRENT_UPDATE (409) máy khác vừa thu tiền đơn này, màn hình đang hiện số cũ;
     *                      PAYMENT_DECREASE_FORBIDDEN (403) nhân viên giảm số đã trả;
     *                      REASON_REQUIRED (400) chủ giảm số đã trả mà không ghi lý do
     */
    @Transactional
    public OrderResponse updatePayment(Long id, UpdatePaymentRequest req, boolean canDecrease) {
        // Bước 1: Lấy đơn VÀ KHOÁ dòng đơn (SELECT ... FOR UPDATE) – tránh hai máy cùng thu / vừa thu vừa huỷ.
        SalesOrder order = findForUpdate(id);

        // Bước 2: Đơn đã huỷ thì không thu tiền. "==" so sánh enum được vì mỗi giá trị enum là duy nhất.
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.badRequest("ORDER_CANCELLED", "Đơn đã huỷ");
        }

        // Bước 2b (25/12/2026): số "đã trả" trên màn hình người bấm có còn đúng với CSDL không?
        // Khoá ở bước 1 chỉ bắt hai yêu cầu chạy LẦN LƯỢT, không biết yêu cầu sau được tính từ số cũ. Ví dụ: đã trả 200.000;
        // Bố thu 300.000 (thành 500.000); màn hình của Mẹ vẫn 200.000, Mẹ thu 400.000 nên gửi tổng 600.000. Không có bước này
        // thì 600.000 ghi đè lên 500.000 – sổ thiếu 300.000. compareTo != 0 nghĩa là hai số khác nhau.
        if (req.expectedPaidAmount().compareTo(order.getPaidAmount()) != 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                    "Số tiền của đơn này đã đổi so với màn hình của bạn: khách đã trả " + Money.vnd(order.getPaidAmount())
                            + ". Có thể máy khác vừa thu, hoặc lần bấm trước đã lưu rồi. Xem lại số còn nợ rồi nhập lại.");
        }

        // Bước 3: Không cho trả quá tổng đơn.
        BigDecimal paid = Money.round(req.paidAmount());
        if (paid.compareTo(order.getTotalAmount()) > 0) {
            throw ApiException.badRequest("INVALID_PAYMENT", "Số tiền đã trả lớn hơn tổng đơn");
        }

        // Bước 3b: Không cho NHÂN VIÊN giảm số tiền đã thu (tránh xoá tiền đã nhận của khách).
        // Ví dụ: đơn đã trả 2.000.000, nhân viên gửi paidAmount = 500.000 -> PAYMENT_DECREASE_FORBIDDEN.
        // Chủ cửa hàng được giảm (sửa khi ghi nhầm).
        BigDecimal before = order.getPaidAmount();           // số cũ, giữ lại để ghi vào ghi chú ở bước 4
        boolean decrease = paid.compareTo(before) < 0;       // true = đang GIẢM số khách đã trả
        if (decrease && !canDecrease) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PAYMENT_DECREASE_FORBIDDEN",
                    "Không được giảm số tiền khách đã trả (đang là " + Money.vnd(before)
                            + "). Nếu ghi nhầm, nhờ chủ cửa hàng sửa.");
        }
        // Bước 3c (25/12/2026): chủ được giảm nhưng PHẢI ghi lý do – giảm tiền đã thu là việc dễ gây nghi ngờ nhất.
        // isBlank(): chuỗi rỗng hoặc chỉ toàn khoảng trắng.
        if (decrease && (req.note() == null || req.note().isBlank())) {
            throw ApiException.badRequest("REASON_REQUIRED", "Nhập lý do khi giảm số tiền khách đã trả.");
        }

        // Bước 4: Cập nhật tiền đã trả + trạng thái thanh toán.
        order.applyPayment(paid);
        if (decrease) {
            // Giảm tiền: GIỮ ghi chú cũ và nối thêm một câu cho biết sửa từ bao nhiêu thành bao nhiêu, vì sao.
            order.setNote(appendNote(order.getNote(), "Sửa số đã trả " + Money.vnd(before) + " thành " + Money.vnd(paid)
                    + ", lý do: " + req.note().trim()));
        } else if (req.note() != null) {
            // Thu thêm: ô ghi chú trên màn hình đã có sẵn ghi chú cũ để sửa tiếp, nên ghi chú mới thay ghi chú cũ.
            order.setNote(req.note());
        }

        // Bước 5 (25/12/2026): ghi nhật ký ai vừa đổi số tiền, từ bao nhiêu thành bao nhiêu. Số không đổi thì thôi không ghi.
        if (paid.compareTo(before) != 0) {
            _activityLog.record(decrease ? ActivityAction.PAYMENT_REDUCE : ActivityAction.PAYMENT_COLLECT,
                    ActivityLogService.REF_ORDER, order.getId(), order.getCode(),
                    "Khách đã trả " + Money.vnd(before) + " → " + Money.vnd(paid)
                            + (decrease ? ", lý do: " + req.note().trim() : ""));
        }
        return OrderResponse.from(order);   // không cần save(): dirty checking
    }

    /**
     * Nối thêm một câu vào ghi chú đơn. Cột note chứa tối đa 500 ký tự: dài quá thì cắt bớt phần CŨ ở đầu, giữ phần mới.
     *
     * Ví dụ: appendNote("Giao chiều mai", "Sửa số đã trả ...") -> "Giao chiều mai | Sửa số đã trả ..."
     */
    private static String appendNote(String oldNote, String extra) {
        String joined = oldNote == null || oldNote.isBlank() ? extra : oldNote + " | " + extra;
        // substring(vị trí): lấy từ vị trí đó tới hết chuỗi.
        return joined.length() <= NOTE_MAX ? joined : joined.substring(joined.length() - NOTE_MAX);
    }

    /**
     * HUỶ ĐƠN ĐÃ HOÀN THÀNH: hoàn lại kho cho từng món, cũng trong MỘT transaction.
     * (Huỷ đơn NHÁP không gọi API – frontend chỉ xoá giỏ hàng.) Chỉ vai trò CHỦ được huỷ (SecurityConfig – D15).
     *
     * Ví dụ: huỷ HD261129-00015 -> ống PPR +5, gạch +2 (sổ kho ghi CANCEL_SALE); đơn không còn tính vào doanh thu.
     *
     * @throws ApiException NOT_FOUND; ORDER_CANCELLED (400) – đơn đã huỷ trước đó
     */
    @Transactional
    public OrderResponse cancel(Long id) {
        // Bước 1: Lấy đơn VÀ KHOÁ dòng đơn, không cho huỷ hai lần (nếu không sẽ hoàn kho hai lần).
        // Khoá cần thiết khi bấm "Huỷ" 2 lần liên tiếp / 2 máy cùng huỷ: yêu cầu thứ hai phải CHỜ yêu cầu đầu
        // xong, rồi đọc lại thấy CANCELLED -> báo lỗi, thay vì cả hai cùng thấy COMPLETED và cùng hoàn kho.
        SalesOrder order = findForUpdate(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.badRequest("ORDER_CANCELLED", "Đơn đã huỷ trước đó");
        }

        // Bước 2: Khoá các sản phẩm trong đơn trước khi cộng tồn.
        List<Long> productIds = order.getItems().stream().map(i -> i.getProduct().getId()).toList();
        Map<Long, Product> locked = _catalogService.lockProductsForUpdate(productIds);

        // Bước 3: Hoàn kho từng món (số dương).
        for (SalesOrderItem item : order.getItems()) {
            _stockLedger.record(locked.get(item.getProduct().getId()), MovementType.CANCEL_SALE,
                    item.getQuantity(), REF_TYPE, order.getId(), "Huỷ " + order.getCode());
        }

        // Bước 4: Đánh dấu đã huỷ.
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());

        // Bước 5 (25/12/2026): ghi nhật ký ai huỷ, kèm số tiền khách đã trả (để biết phải trả lại khách bao nhiêu).
        _activityLog.record(ActivityAction.ORDER_CANCEL, ActivityLogService.REF_ORDER, order.getId(), order.getCode(),
                "Tổng đơn " + Money.vnd(order.getTotalAmount()) + ", khách đã trả " + Money.vnd(order.getPaidAmount()));
        return OrderResponse.from(order);
    }

    /**
     * DOANH THU THEO NGÀY – "API nội bộ" cho module báo cáo (D13), chỉ tính đơn hoàn thành.
     *
     * Ví dụ: dailyRevenue(1/11, 30/11) -> [(17/11, 2 đơn, 1.000.000đ), (18/11, 1 đơn, 500.000đ), ...]
     *
     * @param from ngày bắt đầu (bao gồm)
     * @param to   ngày kết thúc (bao gồm)
     * @return một phần tử cho mỗi ngày CÓ bán hàng, sắp theo ngày
     */
    @Transactional(readOnly = true)
    public List<DailyRevenue> dailyRevenue(LocalDate from, LocalDate to) {
        // Câu SQL thuần trả về mảng Object[] -> đổi từng dòng sang record DailyRevenue cho dễ dùng.
        return _orderRepository.revenueByDay(from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream()
                .map(row -> new DailyRevenue(toLocalDate(row[0]), ((Number) row[1]).longValue(), toBigDecimal(row[2])))
                .toList();
    }

    /**
     * HÀNG BÁN CHẠY trong kỳ – "API nội bộ" cho module báo cáo (F13, D13).
     *
     * Ví dụ: bestSellers(1/11, 30/11, 10, QUANTITY) -> 10 sản phẩm bán nhiều nhất tháng 11 theo số lượng.
     *
     * @param from   ngày bắt đầu (bao gồm)
     * @param to     ngày kết thúc (bao gồm)
     * @param limit  lấy bao nhiêu sản phẩm
     * @param rankBy xếp theo số lượng hay doanh thu
     */
    @Transactional(readOnly = true)
    public List<ProductSales> bestSellers(LocalDate from, LocalDate to, int limit, SalesRankBy rankBy) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        // Chọn câu truy vấn theo cách xếp hạng (toán tử 3 ngôi).
        List<Object[]> rows = rankBy == SalesRankBy.REVENUE
                ? _orderRepository.bestSellersByRevenue(start, end, limit)
                : _orderRepository.bestSellersByQuantity(start, end, limit);
        // Đổi từng dòng Object[] sang record. ((Number) x).longValue(): đổi số kiểu bất kỳ của MySQL sang long.
        return rows.stream()
                .map(r -> new ProductSales(((Number) r[0]).longValue(), (String) r[1], (String) r[2],
                        toBigDecimal(r[3]), toBigDecimal(r[4]), ((Number) r[5]).longValue()))
                .toList();
    }

    /**
     * Thời điểm bán gần nhất của từng sản phẩm – "API nội bộ" cho báo cáo hàng bán chậm (F14, D13).
     *
     * @return Map "productId -> lần bán gần nhất"; sản phẩm chưa bán lần nào thì không có trong Map
     */
    @Transactional(readOnly = true)
    public Map<Long, LocalDateTime> lastSoldAtByProduct() {
        Map<Long, LocalDateTime> result = new HashMap<>();
        for (Object[] r : _orderRepository.lastSoldAtByProduct()) {
            result.put(((Number) r[0]).longValue(), toLocalDateTime(r[1]));
        }
        return result;
    }

    /**
     * Giá vốn theo ngày – "API nội bộ" cho báo cáo lợi nhuận gộp (F15, D13).
     *
     * @return một phần tử cho mỗi ngày có bán hàng
     */
    @Transactional(readOnly = true)
    public List<DailyCost> dailyCost(LocalDate from, LocalDate to) {
        return _orderRepository.costByDay(from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream()
                .map(r -> new DailyCost(toLocalDate(r[0]), Money.round(toBigDecimal(r[1]))))
                .toList();
    }

    // ===== Hàm phụ dùng riêng trong class =====

    /** Đọc đơn và khoá dòng đơn tới hết transaction (xem SalesOrderRepository.findByIdForUpdate). */
    private SalesOrder findForUpdate(Long id) {
        return _orderRepository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Đơn hàng", id));
    }

    /** Lấy đơn kèm người bán và món (chỉ để xem, không khoá); không có -> NOT_FOUND. */
    private SalesOrder findWithItems(Long id) {
        return _orderRepository.findWithItemsById(id).orElseThrow(() -> ApiException.notFound("Đơn hàng", id));
    }

    /**
     * Đổi giá trị ngày do MySQL trả về thành LocalDate.
     * Tuỳ driver, giá trị có thể là java.sql.Date hoặc LocalDate -> kiểm tra từng kiểu.
     * "value instanceof LocalDate d": nếu value là LocalDate thì gán luôn vào biến d (pattern matching, Java 16+).
     */
    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate d) {
            return d;
        }
        if (value instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    /**
     * Đổi giá trị ngày giờ do MySQL trả về thành LocalDateTime
     * (tuỳ driver là java.sql.Timestamp hoặc LocalDateTime).
     */
    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime t) {
            return t;
        }
        if (value instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime();
        }
        return LocalDateTime.parse(value.toString().replace(' ', 'T'));
    }

    /** Đổi giá trị tổng tiền do MySQL trả về thành BigDecimal (null -> 0). */
    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
    }
}
