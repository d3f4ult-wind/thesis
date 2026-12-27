import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * THỬ NHIỀU NGƯỜI DÙNG CÙNG LÚC trên app thật, MySQL thật (thêm 26/12/2026).
 *
 * Trả lời câu hỏi hay gặp nhất khi bảo vệ: "hai người cùng bán cái cuối cùng thì sao?". Thay vì chỉ nói, chạy cho xem.
 *
 * Cách chạy (hướng dẫn đầy đủ ở tools/README.md):
 *   1. Cửa sổ lệnh thứ nhất, mở app ở chế độ demo:
 *        cd E:\thesis\backend
 *        .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
 *   2. Cửa sổ lệnh thứ hai:
 *        cd E:\thesis
 *        java tools\ThuDongThoi.java
 *      App chạy ở cổng khác thì ghi thêm địa chỉ:  java tools\ThuDongThoi.java http://localhost:9090
 *
 * Chương trình tự tạo 3 sản phẩm thử, bắn nhiều yêu cầu cùng một lúc, rồi xem tồn kho và số tiền có đúng không.
 * Xong thì ngừng kinh doanh 3 sản phẩm đó. Các đơn thử vẫn nằm trong dữ liệu demo (tên khách là "Khách thử").
 * Không chạy được trên dữ liệu thật: app không ở chế độ demo thì chương trình tự dừng.
 */
public class ThuDongThoi {

    /** Giá bán của các sản phẩm thử, chọn số tròn cho dễ nhẩm. */
    private static final int PRICE = 10_000;   // dấu gạch dưới chỉ để dễ đọc, 10_000 chính là 10000

    private static ApiClient api;
    private static String owner;   // vé vào cửa của Bố (CHỦ)

    public static void main(String[] args) throws Exception {
        ApiClient.useVietnameseConsole();
        String base = args.length > 0 ? args[0] : "http://localhost:8080";
        api = new ApiClient(base);

        // Bước 1: chỉ chạy ở chế độ demo, đăng nhập bằng tài khoản mẫu.
        try {
            api.requireDemoMode();
        } catch (RuntimeException e) {
            System.out.println("CHƯA CHẠY ĐƯỢC: " + e.getMessage());
            System.exit(1);
        }
        owner = api.token("0900000001", "bo123");
        System.out.println("THỬ NHIỀU NGƯỜI DÙNG CÙNG LÚC trên " + base);

        // Bước 2: tạo 3 sản phẩm riêng để thử, không đụng tới sản phẩm demo có sẵn.
        long lamp = createProduct("Bóng đèn thử", 1);
        long pipe = createProduct("Ống nước thử", 100);
        long tap = createProduct("Vòi nước thử", 100);

        // Bước 3: thử từng tình huống.
        lastOneInStock(lamp);
        sameCartPressedManyTimes(pipe);
        sellWhilePriceChanges(pipe);
        ordersThatCouldBlockEachOther(pipe, tap);
        collectDebtFromOldScreens(tap);
        cancelTheSameOrder(tap);
        sameReceiptPressedManyTimes(tap);
        ledgerMatchesStock(lamp, pipe, tap);

        // Bước 4: dọn: ngừng kinh doanh 3 sản phẩm thử để trang Bán hàng không hiện chúng nữa.
        for (long id : new long[]{lamp, pipe, tap}) {
            api.call("DELETE", "/api/products/" + id, owner, null);
        }
        api.summary();
    }

    // =====================================================================
    // CÁC TÌNH HUỐNG
    // =====================================================================

    /**
     * Kho còn đúng 1 cái, 10 máy cùng bấm bán.
     *
     * Đúng thì chỉ 1 máy bán được. App làm được nhờ OrderService khoá dòng sản phẩm trước khi đọc tồn: máy thứ hai phải đợi máy
     * thứ nhất xong rồi mới được đọc, lúc đó đã thấy còn 0. Bỏ khoá đi thì nhiều máy cùng thấy "còn 1" và cùng bán.
     */
    private static void lastOneInStock(long product) throws Exception {
        List<ApiClient.Reply> r = api.together(10, i -> sell(product, 1, UUID.randomUUID().toString()));
        // stream().filter(...).count(): đếm số câu trả lời thoả điều kiện trong ngoặc.
        long sold = r.stream().filter(ApiClient.Reply::ok).count();
        long outOfStock = r.stream().filter(x -> x.text("code").equals("INSUFFICIENT_STOCK")).count();
        api.check("Kho còn đúng 1 cái, 10 máy cùng bấm bán",
                "1 máy bán được, 9 máy được báo thiếu hàng, tồn còn 0",
                sold + " máy bán được, " + outOfStock + " máy được báo thiếu hàng, tồn còn " + stock(product));
    }

    /**
     * Một giỏ hàng bị bấm lưu 8 lần cùng lúc (mạng chập chờn, bấm loạn lên).
     *
     * Đúng thì chỉ có 1 đơn, vì cả 8 lần gửi cùng một mã giỏ hàng (clientRequestId), cột này trong CSDL không cho trùng.
     */
    private static void sameCartPressedManyTimes(long product) throws Exception {
        BigDecimal before = stock(product);
        String cartId = UUID.randomUUID().toString();   // mã của giỏ hàng, 8 lần đều dùng chung mã này
        List<ApiClient.Reply> r = api.together(8, i -> sell(product, 1, cartId));
        // Lấy mã đơn của các lần thành công rồi bỏ trùng (distinct). Ra 1 nghĩa là mọi lần đều nhận về cùng một đơn.
        long orders = r.stream().filter(ApiClient.Reply::ok).map(x -> x.text("code")).distinct().count();
        api.check("Cùng một giỏ hàng, bấm lưu 8 lần cùng lúc",
                "tạo ra 1 đơn, kho trừ 1",
                "tạo ra " + orders + " đơn, kho trừ " + show(before.subtract(stock(product))));
    }

    /**
     * 20 máy bán một món trong lúc chủ sửa giá món đó 20 lần.
     *
     * Chỗ dễ hỏng: lúc lưu sản phẩm, Hibernate ghi lại MỌI cột, có cả cột tồn. Đọc tồn = 100, có người vừa bán còn 99,
     * rồi lưu giá mới kèm tồn = 100 thì lần bán kia coi như chưa trừ kho. App tránh bằng cách khoá dòng sản phẩm trước khi sửa.
     */
    private static void sellWhilePriceChanges(long product) throws Exception {
        BigDecimal before = stock(product);
        String form = api.call("GET", "/api/products/" + product, owner, null).body();
        ApiClient.Reply p = new ApiClient.Reply(200, form, "");
        List<ApiClient.Reply> r = api.together(40, i -> i % 2 == 0   // số chẵn thì bán, số lẻ thì sửa giá
                ? sell(product, 1, UUID.randomUUID().toString())
                : api.call("PUT", "/api/products/" + product, owner, productJson(p.text("name"), p.text("code"),
                        p.number("categoryId").longValue(), PRICE + i * 100, null)));
        long failed = r.stream().filter(x -> !x.ok()).count();
        api.check("20 máy bán một món, đúng lúc chủ sửa giá món đó 20 lần",
                "0 yêu cầu bị lỗi, kho trừ đúng 20",
                failed + " yêu cầu bị lỗi, kho trừ đúng " + show(before.subtract(stock(product))));
    }

    /**
     * 20 đơn cùng lúc, mỗi đơn hai món. Một nửa xếp A trước B, một nửa xếp B trước A.
     *
     * Chỗ dễ hỏng: đơn này giữ A chờ B, đơn kia giữ B chờ A, hai bên đợi nhau mãi (gọi là deadlock).
     * App luôn khoá sản phẩm theo id từ nhỏ tới lớn, không theo thứ tự trong giỏ, nên không bao giờ giữ chéo nhau.
     */
    private static void ordersThatCouldBlockEachOther(long a, long b) throws Exception {
        BigDecimal beforeA = stock(a);
        BigDecimal beforeB = stock(b);
        List<ApiClient.Reply> r = api.together(20, i -> {
            long first = i % 2 == 0 ? a : b;
            long second = i % 2 == 0 ? b : a;
            return api.call("POST", "/api/orders", owner, "{\"customerName\":\"Khách thử\",\"paymentMethod\":\"CASH\",\"items\":["
                    + item(first, 1) + "," + item(second, 1) + "]}");
        });
        long failed = r.stream().filter(x -> !x.ok()).count();
        api.check("20 đơn cùng lúc, nửa số đơn xếp món A trước B, nửa còn lại xếp B trước A",
                "0 đơn bị kẹt, mỗi món trừ đúng 20 và 20",
                failed + " đơn bị kẹt, mỗi món trừ đúng " + show(beforeA.subtract(stock(a)))
                        + " và " + show(beforeB.subtract(stock(b))));
    }

    /**
     * 10 máy cùng mở một đơn còn nợ, cùng thấy "đã trả 0 đ", cùng thu thêm 10.000 đ.
     *
     * Đúng thì máy đầu thu được. 9 máy sau đang nhìn số cũ nên phải được báo tải lại, không được ghi đè lên số mới.
     * Máy chủ biết nhờ mỗi máy gửi kèm số cũ đang thấy (expectedPaidAmount).
     */
    private static void collectDebtFromOldScreens(long product) throws Exception {
        ApiClient.Reply order = api.call("POST", "/api/orders", owner,
                "{\"customerName\":\"Khách thử\",\"paymentMethod\":\"CASH\",\"paidAmount\":0,\"items\":[" + item(product, 10) + "]}");
        String path = "/api/orders/" + order.number("id") + "/payment";
        List<ApiClient.Reply> r = api.together(10,
                i -> api.call("PATCH", path, owner, "{\"paidAmount\":10000,\"expectedPaidAmount\":0}"));
        long collected = r.stream().filter(ApiClient.Reply::ok).count();
        long reload = r.stream().filter(x -> x.text("code").equals("CONCURRENT_UPDATE")).count();
        BigDecimal paid = api.call("GET", "/api/orders/" + order.number("id"), owner, null).number("paidAmount");
        api.check("10 máy cùng thu nợ một đơn, máy nào cũng đang nhìn số cũ",
                "1 máy thu được, 9 máy được báo tải lại, khách đã trả 10000",
                collected + " máy thu được, " + reload + " máy được báo tải lại, khách đã trả " + show(paid));
    }

    /**
     * 5 máy cùng huỷ một đơn.
     *
     * Đúng thì hàng chỉ quay lại kho một lần. App khoá dòng đơn trước rồi mới xem đơn đã huỷ chưa.
     */
    private static void cancelTheSameOrder(long product) throws Exception {
        BigDecimal before = stock(product);
        BigDecimal orderId = sell(product, 5, UUID.randomUUID().toString()).number("id");
        List<ApiClient.Reply> r = api.together(5, i -> api.call("POST", "/api/orders/" + orderId + "/cancel", owner, null));
        long cancelled = r.stream().filter(ApiClient.Reply::ok).count();
        api.check("Bán 5 cái rồi 5 máy cùng huỷ đơn đó",
                "1 máy huỷ được, tồn quay về đúng như trước khi bán (lệch 0)",
                cancelled + " máy huỷ được, tồn quay về đúng như trước khi bán (lệch "
                        + show(stock(product).subtract(before)) + ")");
    }

    /** Một phiếu nhập 7 cái bị bấm lưu 5 lần cùng lúc: kho chỉ được cộng 7, không phải 35. */
    private static void sameReceiptPressedManyTimes(long product) throws Exception {
        BigDecimal before = stock(product);
        String receipt = "{\"clientRequestId\":\"" + UUID.randomUUID() + "\",\"items\":[{\"productId\":" + product
                + ",\"quantity\":7,\"costPrice\":8000}]}";
        List<ApiClient.Reply> r = api.together(5, i -> api.call("POST", "/api/inventory/receipts", owner, receipt));
        long receipts = r.stream().filter(ApiClient.Reply::ok).map(x -> x.text("code")).distinct().count();
        api.check("Cùng một phiếu nhập 7 cái, bấm lưu 5 lần cùng lúc",
                "tạo ra 1 phiếu, kho cộng 7",
                "tạo ra " + receipts + " phiếu, kho cộng " + show(stock(product).subtract(before)));
    }

    /**
     * Sau tất cả những lần bắn ở trên, cộng sổ kho lại phải ra đúng số tồn.
     *
     * Đây là cách kiểm chung cho mọi tình huống: chỉ cần một lần tồn đổi mà không ghi sổ, hoặc ghi sổ hai lần, là lệch ngay.
     */
    private static void ledgerMatchesStock(long... products) {   // "long..." = truyền bao nhiêu số cũng được
        int wrong = 0;
        for (long id : products) {
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal change : api.call("GET", "/api/inventory/movements?productId=" + id, owner, null).numbers("quantityChange")) {
                sum = sum.add(change);
            }
            // compareTo == 0: bằng nhau về giá trị. Không dùng equals vì với BigDecimal thì 5 và 5.00 bị coi là khác.
            if (sum.compareTo(stock(id)) != 0) {
                wrong++;
            }
        }
        api.check("Cộng sổ kho của cả 3 món rồi so với tồn", "0 món bị lệch", wrong + " món bị lệch");
    }

    // =====================================================================
    // HÀM PHỤ
    // =====================================================================

    /** Tạo một sản phẩm thử trong nhóm hàng đầu tiên của dữ liệu demo, trả về id. */
    private static long createProduct(String name, int openingStock) {
        long category = api.call("GET", "/api/categories", owner, null).number("id").longValue();
        // nanoTime() là một con số luôn tăng; ghép 6 số cuối vào mã để chạy nhiều lần không bị trùng mã sản phẩm.
        String code = "THU" + openingStock + "-" + System.nanoTime() % 1_000_000;
        ApiClient.Reply r = api.call("POST", "/api/products", owner, productJson(name, code, category, PRICE, openingStock));
        if (!r.ok()) {
            throw new IllegalStateException("Không tạo được sản phẩm thử: " + r.body());
        }
        return r.number("id").longValue();
    }

    private static String productJson(String name, String code, long category, int salePrice, Integer openingStock) {
        return "{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"categoryId\":" + category + ",\"unit\":\"cái\",\"salePrice\":"
                + salePrice + ",\"costPrice\":8000,\"lowStockThreshold\":0"
                + (openingStock == null ? "" : ",\"initialStock\":" + openingStock) + "}";
    }

    /** Bán một món, khách trả đủ. cartId là mã của giỏ hàng. */
    private static ApiClient.Reply sell(long product, int quantity, String cartId) {
        return api.call("POST", "/api/orders", owner, "{\"customerName\":\"Khách thử\",\"paymentMethod\":\"CASH\",\"clientRequestId\":\""
                + cartId + "\",\"items\":[" + item(product, quantity) + "]}");
    }

    private static String item(long product, int quantity) {
        return "{\"productId\":" + product + ",\"quantity\":" + quantity + ",\"unitPrice\":" + PRICE + "}";
    }

    /** Tồn hiện tại của một sản phẩm, đọc lại từ máy chủ. */
    private static BigDecimal stock(long product) {
        return api.call("GET", "/api/products/" + product, owner, null).number("stockQty").stripTrailingZeros();
    }

    /** Viết số cho gọn: 20.00 thành "20". */
    private static String show(BigDecimal n) {
        return n.stripTrailingZeros().toPlainString();
    }
}
