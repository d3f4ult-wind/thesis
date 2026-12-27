package com.thesis.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.inventory.StockMovement;
import com.thesis.backend.entity.inventory.StockReceipt;
import com.thesis.backend.entity.order.SalesOrder;
import com.thesis.backend.entity.seller.Seller;
import com.thesis.backend.repository.catalog.CategoryRepository;
import com.thesis.backend.repository.catalog.ProductRepository;
import com.thesis.backend.repository.catalog.SupplierRepository;
import com.thesis.backend.repository.inventory.StockMovementRepository;
import com.thesis.backend.repository.inventory.StockReceiptRepository;
import com.thesis.backend.repository.order.SalesOrderRepository;
import com.thesis.backend.repository.seller.SellerRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.catalog.CatalogService;
import com.thesis.backend.service.inventory.InventoryService;
import com.thesis.backend.service.inventory.StockLedger;
import com.thesis.backend.service.order.OrderService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * CỬA HÀNG GIẢ ĐỂ TEST (25/12/2026) – dùng chung cho OrderServiceTest và InventoryServiceTest.
 *
 * Phần THẬT: OrderService, InventoryService, CatalogService, StockLedger – đúng code đang chạy trong ứng dụng.
 * Phần GIẢ : các repository (chỗ nói chuyện với MySQL). Dữ liệu nằm trong mấy cái Map / List ở dưới, nên test chạy rất nhanh,
 *            không cần MySQL và không đụng vào dữ liệu thật.
 *
 * Giới hạn: không thử được khoá dòng và rollback của MySQL. Hai thứ đó phải thử trên ứng dụng thật (xem design/NHAT_KY_SUA_LOI.md).
 */
public class FakeShop {

    /** Người bán duy nhất của cửa hàng giả. */
    public static final long SELLER_ID = 1L;

    // "Các bảng" của CSDL giả.
    private final Map<Long, Product> products = new HashMap<>();
    private final Map<Long, BigDecimal> openingStock = new HashMap<>();   // tồn lúc bắt đầu, để đối chiếu với sổ kho
    public final Map<Long, SalesOrder> orders = new HashMap<>();
    public final Map<Long, StockReceipt> receipts = new HashMap<>();
    public final List<StockMovement> ledger = new ArrayList<>();

    /** Nhật ký thao tác giả – test dùng verify(shop.activityLog) để kiểm tra có ghi nhật ký không. */
    public final ActivityLogService activityLog = mock(ActivityLogService.class);

    public final OrderService orderService;
    public final InventoryService inventoryService;

    public FakeShop() {
        ProductRepository productRepo = mock(ProductRepository.class);
        SalesOrderRepository orderRepo = mock(SalesOrderRepository.class);
        SellerRepository sellerRepo = mock(SellerRepository.class);
        StockReceiptRepository receiptRepo = mock(StockReceiptRepository.class);
        StockMovementRepository movementRepo = mock(StockMovementRepository.class);

        // thenAnswer(call -> ...): thay vì trả một giá trị cố định, chạy một đoạn code mỗi khi hàm được gọi.
        // call.getArgument(0) = tham số đầu tiên của lần gọi đó.
        when(productRepo.findAllByIdForUpdate(any())).thenAnswer(call -> {
            Collection<Long> ids = call.getArgument(0);
            // filter(Objects::nonNull): bỏ các id không có sản phẩm, giống MySQL không trả dòng nào cho id lạ.
            return ids.stream().map(products::get).filter(Objects::nonNull).toList();
        });

        when(orderRepo.save(any())).thenAnswer(call -> {
            SalesOrder o = call.getArgument(0);
            if (o.getId() == null) {
                o.setId(orders.size() + 1L);   // giả việc MySQL tự tăng id
            }
            orders.put(o.getId(), o);
            return o;
        });
        when(orderRepo.findByIdForUpdate(any())).thenAnswer(call -> Optional.ofNullable(orders.get(call.<Long>getArgument(0))));
        when(orderRepo.findByClientRequestId(any())).thenAnswer(call -> orders.values().stream()
                .filter(o -> call.getArgument(0).equals(o.getClientRequestId())).findFirst());

        when(receiptRepo.save(any())).thenAnswer(call -> {
            StockReceipt r = call.getArgument(0);
            if (r.getId() == null) {
                r.setId(receipts.size() + 1L);
            }
            receipts.put(r.getId(), r);
            return r;
        });
        when(receiptRepo.findByClientRequestId(any())).thenAnswer(call -> receipts.values().stream()
                .filter(r -> call.getArgument(0).equals(r.getClientRequestId())).findFirst());

        when(movementRepo.save(any())).thenAnswer(call -> {
            ledger.add(call.getArgument(0));
            return call.getArgument(0);
        });

        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.setName("Mẹ");
        seller.setActive(true);
        when(sellerRepo.findById(SELLER_ID)).thenReturn(Optional.of(seller));

        // Ghép các service thật lại với nhau, giống việc Spring làm lúc ứng dụng khởi động.
        StockLedger stockLedger = new StockLedger(movementRepo);
        CatalogService catalogService = new CatalogService(mock(CategoryRepository.class), mock(SupplierRepository.class),
                productRepo, stockLedger, activityLog);
        orderService = new OrderService(orderRepo, catalogService, sellerRepo, stockLedger, activityLog);
        inventoryService = new InventoryService(catalogService, receiptRepo, movementRepo, stockLedger, activityLog);
    }

    /** Thêm một sản phẩm vào cửa hàng giả. Số viết dạng chuỗi cho giống cách BigDecimal đọc, ví dụ "45.5". */
    public Product addProduct(long id, String name, String salePrice, String costPrice, String stock) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setUnit("cái");
        p.setSalePrice(new BigDecimal(salePrice));
        p.setCostPrice(new BigDecimal(costPrice));
        p.setStockQty(new BigDecimal(stock));
        p.setActive(true);
        products.put(id, p);
        openingStock.put(id, p.getStockQty());
        return p;
    }

    /**
     * QUY TẮC PHẢI LUÔN ĐÚNG: tồn hiện tại = tồn ban đầu + tổng mọi dòng sổ kho của sản phẩm đó.
     * Sai quy tắc này nghĩa là có chỗ nào đó đổi tồn mà không ghi sổ, hoặc ghi sổ mà không đổi tồn.
     */
    public void assertStockMatchesLedger() {
        for (Product p : products.values()) {
            BigDecimal expected = openingStock.get(p.getId());
            for (StockMovement m : ledger) {
                if (m.getProduct() == p) {
                    expected = expected.add(m.getQuantityChange());
                    // Cột "tồn sau" của từng dòng cũng phải khớp khi cộng dồn từ trên xuống.
                    assertThat(m.getStockAfter()).as("tồn sau của %s", p.getName()).isEqualByComparingTo(expected);
                }
            }
            assertThat(p.getStockQty()).as("tồn của %s", p.getName()).isEqualByComparingTo(expected);
        }
    }
}
