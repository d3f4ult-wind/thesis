package com.thesis.backend.service.inventory;

import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.dto.inventory.request.AdjustStockRequest;
import com.thesis.backend.dto.inventory.request.CreateReceiptRequest;
import com.thesis.backend.dto.inventory.response.MovementResponse;
import com.thesis.backend.dto.inventory.response.ReceiptResponse;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.inventory.MovementType;
import com.thesis.backend.entity.inventory.StockReceipt;
import com.thesis.backend.entity.inventory.StockReceiptItem;
import com.thesis.backend.repository.inventory.StockMovementRepository;
import com.thesis.backend.repository.inventory.StockReceiptRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.catalog.CatalogService;
import com.thesis.backend.shared.constant.Limits;
import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.util.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NGHIỆP VỤ KHO: nhập hàng, kiểm kê, hàng sắp hết, xem sổ kho (quyết định D17).
 *
 * Theo D13: dữ liệu sản phẩm / nhà phân phối thuộc module catalog -> đọc qua CatalogService,
 * không gọi thẳng ProductRepository / SupplierRepository.
 * Mọi thay đổi tồn đi qua StockLedger.
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    /** Định dạng ngày trong mã phiếu: 30/11/2026 -> "261130". */
    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final CatalogService _catalogService;
    private final StockReceiptRepository _receiptRepository;
    private final StockMovementRepository _movementRepository;
    private final StockLedger _stockLedger;
    /** Ghi lại ai nhập hàng, ai kiểm kê (25/12/2026). */
    private final ActivityLogService _activityLog;

    /**
     * NHẬP HÀNG: tạo phiếu nhập -> cộng tồn kho -> (tuỳ chọn) cập nhật giá nhập. Tất cả trong 1 transaction.
     *
     * Ví dụ: nhập 50 cây ống PPR giá 32.000đ từ NPP A
     *   -> phiếu PN261130-00003, tổng 1.600.000đ; tồn ống PPR +50; giá nhập ống PPR = 32.000đ;
     *      sổ kho thêm dòng "RECEIPT +50".
     *
     * @param req dữ liệu phiếu nhập
     * @return phiếu nhập vừa tạo (tóm tắt)
     * @throws ApiException NOT_FOUND (sản phẩm / nhà phân phối không tồn tại);
     *                      RECEIPT_ALREADY_SAVED (409) – phiếu đã lưu ở lần bấm trước nhưng lần này nội dung khác
     */
    @Transactional
    public ReceiptResponse createReceipt(CreateReceiptRequest req) {
        // Bước 0 (25/12/2026): phiếu này đã lưu ở lần bấm trước chưa? (mạng đứt sau khi máy chủ lưu xong -> bấm lại)
        // Đã lưu -> trả lại đúng phiếu đó, KHÔNG cộng kho lần nữa.
        ReceiptResponse alreadySaved = findAlreadySaved(req);
        if (alreadySaved != null) {
            return alreadySaved;
        }

        // Bước 1: Khoá các sản phẩm sẽ được cộng tồn (tránh người khác bán / nhập cùng lúc làm sai số).
        // .map(CreateReceiptRequest.Item::productId): lấy ra productId của từng dòng.
        Map<Long, Product> products = _catalogService.lockProductsForUpdate(
                req.items().stream().map(CreateReceiptRequest.Item::productId).toList());

        // Mặc định (null) là có cập nhật giá nhập.
        boolean updateCost = req.updateCostPrice() == null || req.updateCostPrice();

        // Bước 2: Tạo phần đầu phiếu.
        StockReceipt receipt = new StockReceipt();
        receipt.setReceiptDate(LocalDateTime.now());
        receipt.setNote(req.note());
        receipt.setClientRequestId(req.clientRequestId());   // mã lần bấm lưu – dùng cho bước 0 của lần bấm sau
        if (req.supplierId() != null) {
            // Chỉ nhận NPP đang hợp tác (NPP đã ẩn -> lỗi SUPPLIER_INACTIVE).
            receipt.setSupplier(_catalogService.getActiveSupplier(req.supplierId()));
        }

        // Bước 3: Tạo từng dòng và cộng dồn tổng tiền.
        BigDecimal total = BigDecimal.ZERO;
        for (CreateReceiptRequest.Item i : req.items()) {
            Product p = products.get(i.productId());
            // Sản phẩm đã ngừng kinh doanh thì không nhập thêm (muốn nhập: "Kinh doanh lại" trước).
            if (!p.isActive()) {
                throw ApiException.badRequest("PRODUCT_INACTIVE",
                        "Sản phẩm \"" + p.getName() + "\" đã ngừng kinh doanh, không nhập hàng được. "
                                + "Kinh doanh lại sản phẩm trước nếu cần.");
            }
            StockReceiptItem item = new StockReceiptItem();
            item.setProduct(p);
            item.setQuantity(i.quantity());
            item.setCostPrice(Money.round(i.costPrice()));
            // multiply = nhân (BigDecimal không dùng dấu *)
            item.setLineTotal(Money.round(i.costPrice().multiply(i.quantity())));
            receipt.addItem(item);
            total = total.add(item.getLineTotal());
        }
        // Chặn phiếu quá lớn (gõ nhầm thêm vài số 0) – tránh tràn cột tiền trong CSDL.
        if (total.compareTo(Limits.MAX_DOCUMENT_TOTAL) > 0) {
            throw ApiException.badRequest("RECEIPT_TOO_LARGE",
                    "Tổng tiền phiếu nhập quá lớn (" + Money.vnd(total) + "). Kiểm tra lại số lượng / giá nhập.");
        }
        receipt.setTotalAmount(total);

        // Bước 4: Lưu phiếu (cascade lưu luôn các dòng). Sau save, receipt đã có id do MySQL tự tăng.
        _receiptRepository.save(receipt);
        // Sinh mã phiếu từ ngày + id, ví dụ "PN261130-00003". %05d = số nguyên, đủ 5 chữ số, thêm 0 phía trước.
        receipt.setCode(String.format("PN%s-%05d", receipt.getReceiptDate().format(CODE_DATE), receipt.getId()));

        // Bước 5: Cộng tồn kho (qua sổ kho) và cập nhật giá nhập.
        for (StockReceiptItem item : receipt.getItems()) {
            Product p = item.getProduct();
            _stockLedger.record(p, MovementType.RECEIPT, item.getQuantity(), "STOCK_RECEIPT", receipt.getId(), null);
            if (updateCost) {
                p.setCostPrice(item.getCostPrice());
            }
        }

        // Bước 6 (25/12/2026): ghi nhật ký ai vừa nhập hàng.
        _activityLog.record(ActivityAction.STOCK_RECEIPT, ActivityLogService.REF_RECEIPT, receipt.getId(), receipt.getCode(),
                receipt.getItems().size() + " mặt hàng, tổng " + Money.vnd(total));
        return ReceiptResponse.from(receipt);
    }

    /**
     * Tìm phiếu nhập đã lưu với cùng mã lần bấm lưu (dùng ở bước 0 của createReceipt).
     * Cách làm giống OrderService.findAlreadySaved – xem ví dụ ở đó.
     *
     * @return phiếu đã lưu; null nếu đây là lần bấm đầu tiên (hoặc không gửi mã)
     * @throws ApiException 409 RECEIPT_ALREADY_SAVED nếu phiếu đã lưu nhưng nội dung gửi lần này khác lần trước
     */
    private ReceiptResponse findAlreadySaved(CreateReceiptRequest req) {
        if (req.clientRequestId() == null) {
            return null;
        }
        StockReceipt saved = _receiptRepository.findByClientRequestId(req.clientRequestId()).orElse(null);
        if (saved == null) {
            return null;
        }
        // So từng dòng: cùng sản phẩm, cùng số lượng, cùng giá nhập. Khác -> người nhập đã sửa phiếu sau lần bấm đầu.
        boolean same = saved.getItems().size() == req.items().size();
        for (int k = 0; same && k < req.items().size(); k++) {   // "same &&": đã thấy khác thì dừng vòng lặp ngay
            StockReceiptItem a = saved.getItems().get(k);
            CreateReceiptRequest.Item b = req.items().get(k);
            same = a.getProduct().getId().equals(b.productId())
                    && a.getQuantity().compareTo(b.quantity()) == 0
                    && a.getCostPrice().compareTo(Money.round(b.costPrice())) == 0;
        }
        if (!same) {
            throw new ApiException(HttpStatus.CONFLICT, "RECEIPT_ALREADY_SAVED",
                    "Lần bấm trước phiếu đã được lưu rồi: " + saved.getCode() + ", " + saved.getItems().size()
                            + " dòng, tổng " + Money.vnd(saved.getTotalAmount())
                            + ". Phần bạn vừa sửa CHƯA được lưu.");
        }
        return ReceiptResponse.from(saved);
    }

    /** 50 phiếu nhập gần nhất. */
    @Transactional(readOnly = true)
    public List<ReceiptResponse> recentReceipts() {
        return _receiptRepository.findTop50ByOrderByReceiptDateDesc().stream().map(ReceiptResponse::from).toList();
    }

    /**
     * KIỂM KÊ: đặt tồn = số đếm thực tế; chênh lệch được ghi vào sổ kho (ADJUSTMENT).
     *
     * Ví dụ: hệ thống 120, thực tế 118 -> chênh lệch -2 -> tồn thành 118.
     *
     * @throws ApiException NOT_FOUND; NO_CHANGE (thực tế bằng hệ thống, không cần điều chỉnh);
     *                      CONCURRENT_UPDATE (409) – tồn vừa đổi trong lúc đếm (có người bán / nhập)
     */
    @Transactional
    public MovementResponse adjust(AdjustStockRequest req) {
        // Bước 1: Khoá sản phẩm. List.of(x): tạo nhanh danh sách một phần tử.
        Product p = _catalogService.lockProductsForUpdate(List.of(req.productId())).get(req.productId());

        // Bước 1b (25/12/2026): tồn trên màn hình người đếm có còn đúng không? (ví dụ ở AdjustStockRequest)
        if (req.expectedStockQty() != null && req.expectedStockQty().compareTo(p.getStockQty()) != 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                    "Tồn trên hệ thống vừa đổi thành " + plain(p.getStockQty()) + " " + p.getUnit()
                            + " (có người vừa bán hoặc nhập hàng). Đếm lại rồi nhập số mới.");
        }

        // Bước 2: Tính chênh lệch = thực tế - hệ thống. subtract = trừ.
        BigDecimal diff = req.actualQty().subtract(p.getStockQty());
        if (diff.signum() == 0) {
            throw ApiException.badRequest("NO_CHANGE", "Số lượng thực tế bằng tồn trên hệ thống, không cần điều chỉnh");
        }

        // Bước 3: Ghi sổ kho (StockLedger tự cộng chênh lệch vào tồn).
        BigDecimal before = p.getStockQty();   // giữ lại số cũ trước khi StockLedger đổi, để ghi nhật ký
        String note = req.note() == null ? "Kiểm kê" : req.note();
        MovementResponse movement = MovementResponse.from(
                _stockLedger.record(p, MovementType.ADJUSTMENT, diff, null, null, note));

        // Bước 4 (25/12/2026): ghi nhật ký ai vừa sửa tồn kho.
        _activityLog.record(ActivityAction.STOCK_ADJUST, ActivityLogService.REF_PRODUCT, p.getId(), p.getName(),
                "Tồn " + plain(before) + " → " + plain(req.actualQty()) + " " + p.getUnit()
                        + (req.note() == null ? "" : ", ghi chú: " + req.note()));
        return movement;
    }

    /** Số lượng viết cho dễ đọc: 118.00 -> "118", 45.50 -> "45.5". */
    private static String plain(BigDecimal qty) {
        // stripTrailingZeros: bỏ số 0 thừa ở cuối; toPlainString: không viết kiểu 1.2E+2.
        return qty.stripTrailingZeros().toPlainString();
    }

    /** Hàng sắp hết / hết hàng (dữ liệu lấy qua module catalog). */
    public List<ProductResponse> lowStock() {
        return _catalogService.lowStockProducts();
    }

    /** Sổ kho của một sản phẩm (100 dòng gần nhất). */
    @Transactional(readOnly = true)
    public List<MovementResponse> movements(Long productId) {
        return _movementRepository.findTop100ByProductIdOrderByIdDesc(productId).stream()
                .map(MovementResponse::from).toList();
    }
}
