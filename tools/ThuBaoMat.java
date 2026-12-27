import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * TỰ THỬ BẢO MẬT của chính app này, ở chế độ demo (thêm 26/12/2026).
 *
 * Trả lời câu hỏi "em kiểm tra bảo mật thế nào?". Chương trình đóng vai người dùng xấu, làm những việc app phải chặn, rồi xem
 * app có chặn thật không: nhân viên xem doanh thu, dò PIN, dò mật khẩu, sửa nội dung vé vào cửa, gửi file giả làm ảnh…
 *
 * Cách chạy (hướng dẫn đầy đủ ở tools/README.md):
 *   1. Mở app ở chế độ demo (cửa sổ lệnh thứ nhất).
 *   2. Cửa sổ lệnh thứ hai:  cd E:\thesis   rồi   java tools\ThuBaoMat.java
 *
 * Chương trình tự tạo 3 tài khoản thử, không dò trên tài khoản demo có sẵn (dò là bị khoá). Xong thì khoá 3 tài khoản đó lại.
 * App không ở chế độ demo thì chương trình tự dừng.
 */
public class ThuBaoMat {

    /**
     * AI ĐƯỢC GỌI API NÀO: 45 dòng, mỗi dòng gồm cách gọi, địa chỉ, các vai trò được phép.
     *
     * {id} sẽ được thay bằng id của một tài khoản thử. Số 999999 là id không tồn tại: người có quyền thì nhận câu
     * "không tìm thấy", nên thử được cả API xoá, API huỷ mà không làm hỏng dữ liệu demo.
     *
     * Khi thêm API mới vào app thì thêm một dòng ở đây.
     */
    // Ba dấu nháy kép """ mở một chuỗi nhiều dòng (text block, từ Java 15).
    private static final String RULES = """
            GET    /api/admin/users                                    ADMIN
            POST   /api/admin/users                                    ADMIN
            PUT    /api/admin/users/{id}                               ADMIN
            POST   /api/admin/users/{id}/reset-password                ADMIN
            POST   /api/admin/users/{id}/reset-pin                     ADMIN
            GET    /api/admin/errors                                   ADMIN
            GET    /api/reports/revenue?from=2026-12-01&to=2026-12-25          CHU
            GET    /api/reports/revenue/export?from=2026-12-01&to=2026-12-25   CHU
            GET    /api/reports/best-sellers?from=2026-12-01&to=2026-12-25     CHU
            GET    /api/reports/slow-moving                            CHU
            GET    /api/reports/gross-profit?from=2026-12-01&to=2026-12-25     CHU
            GET    /api/activity                                       CHU ADMIN
            GET    /api/activity/orders/1                              CHU
            POST   /api/orders/999999/cancel                           CHU
            POST   /api/inventory/adjustments                          CHU
            POST   /api/products                                       CHU
            PUT    /api/products/1                                     CHU
            DELETE /api/products/999999                                CHU
            POST   /api/products/999999/restore                        CHU
            POST   /api/products/1/image                               CHU
            DELETE /api/products/999999/image                          CHU
            POST   /api/categories                                     CHU
            PUT    /api/categories/1                                   CHU
            DELETE /api/categories/999999                              CHU
            POST   /api/suppliers                                      CHU
            PUT    /api/suppliers/1                                    CHU
            DELETE /api/suppliers/999999                               CHU
            POST   /api/sellers                                        CHU
            GET    /api/products                                       CHU NHAN_VIEN
            GET    /api/products/1                                     CHU NHAN_VIEN
            GET    /api/categories                                     CHU NHAN_VIEN
            GET    /api/suppliers                                      CHU NHAN_VIEN
            GET    /api/sellers                                        CHU NHAN_VIEN
            GET    /api/orders                                         CHU NHAN_VIEN
            GET    /api/orders/1                                       CHU NHAN_VIEN
            POST   /api/orders                                         CHU NHAN_VIEN
            PATCH  /api/orders/999999/payment                          CHU NHAN_VIEN
            GET    /api/inventory/low-stock                            CHU NHAN_VIEN
            GET    /api/inventory/receipts                             CHU NHAN_VIEN
            POST   /api/inventory/receipts                             CHU NHAN_VIEN
            GET    /api/inventory/movements?productId=1                CHU NHAN_VIEN
            GET    /api/shop                                           CHU NHAN_VIEN
            GET    /api/khong-ton-tai                                  CHU NHAN_VIEN
            GET    /api/auth/me                                        CHU NHAN_VIEN ADMIN
            GET    /api/auth/switchable-users                          CHU NHAN_VIEN ADMIN
            """;

    /** Mật khẩu và PIN của các tài khoản thử. Tài khoản này chỉ có trong dữ liệu demo và bị khoá khi chạy xong. */
    private static final String PASSWORD = "mat khau thu 2468";
    private static final String PIN = "7391";

    private static ApiClient api;
    private static String admin;
    private static String owner;

    /** Tài khoản thử: id, SĐT đăng nhập. */
    private record TestAccount(String id, String phone) {
    }

    public static void main(String[] args) throws Exception {
        ApiClient.useVietnameseConsole();
        String base = args.length > 0 ? args[0] : "http://localhost:8080";
        api = new ApiClient(base);
        try {
            api.requireDemoMode();
        } catch (RuntimeException e) {
            System.out.println("CHƯA CHẠY ĐƯỢC: " + e.getMessage());
            System.exit(1);
        }
        admin = api.token("0900000000", "admin123");
        owner = api.token("0900000001", "bo123");
        System.out.println("TỰ THỬ BẢO MẬT trên " + base);

        // Ba tài khoản NHÂN VIÊN riêng để thử: một người đi dò, hai người bị dò.
        TestAccount attacker = createStaff("Kẻ dò");
        TestAccount victim1 = createStaff("Bị dò 1");
        TestAccount victim2 = createStaff("Bị dò 2");
        try {
            permissions(attacker);
            staffCannotReducePayment();
            guessPin(attacker, victim1);
            guessPinAllAtOnce(attacker, victim2);
            guessPassword(victim1);
            forgedTokens(attacker);
            resetPasswordKillsOldSessions(victim2);
            weakSecrets(victim2);
            sqlInjection();
            fileDisguisedAsImage();
            errorsDoNotLeak();
            securityHeaders();
            activityLogRemembers();
            lockedAccountIsKickedOut(attacker);
        } finally {
            // finally: chạy dù ở trên có lỗi hay không, để không bỏ quên tài khoản thử đang mở.
            for (TestAccount a : List.of(attacker, victim1, victim2)) {
                api.call("PUT", "/api/admin/users/" + a.id(), admin, "{\"active\":false}");
            }
        }
        api.summary();
    }

    // =====================================================================
    // PHÂN QUYỀN
    // =====================================================================

    /**
     * Gọi từng API trong bảng RULES bằng cả bốn loại người, xem ai vào được, ai bị chặn.
     *
     * Phải là: chưa đăng nhập thì 401, đăng nhập mà không có quyền thì 403, có quyền thì vào được
     * (có thể nhận 400 hoặc 404 vì nội dung gửi lên để trống, miễn không phải 401, 403 và không phải lỗi 500).
     */
    private static void permissions(TestAccount someone) {
        // LinkedHashMap: bảng tra "tên -> giá trị", giữ đúng thứ tự lúc thêm vào.
        Map<String, String> people = new LinkedHashMap<>();
        people.put("KHACH", null);   // chưa đăng nhập
        people.put("ADMIN", admin);
        people.put("CHU", owner);
        people.put("NHAN_VIEN", api.token("0900000004", "nhanvien123"));

        int count = 0;
        List<String> wrong = new ArrayList<>();
        // strip(): bỏ khoảng trắng hai đầu. lines(): tách thành từng dòng.
        for (String line : RULES.strip().lines().toList()) {
            // split("\\s+", 3): cắt ở chỗ có khoảng trắng, tối đa 3 phần: cách gọi, địa chỉ, các vai trò được phép.
            String[] part = line.strip().split("\\s+", 3);
            String path = part[1].replace("{id}", someone.id());
            for (Map.Entry<String, String> p : people.entrySet()) {
                boolean allowed = List.of(part[2].split(" ")).contains(p.getKey());
                int status = api.call(part[0], path, p.getValue(), part[0].equals("GET") ? null : "{}").status();
                boolean right = p.getKey().equals("KHACH") ? status == 401
                        : allowed ? status != 401 && status != 403 && status < 500
                        : status == 403;
                count++;
                if (!right) {
                    wrong.add(p.getKey() + " gọi " + part[0] + " " + path + " ra " + status);
                }
            }
        }
        api.check("Phân quyền: gọi từng API bằng 4 loại người (chưa đăng nhập, ADMIN, CHỦ, NHÂN VIÊN)",
                "180 lần gọi, 0 lần sai []", count + " lần gọi, " + wrong.size() + " lần sai " + wrong);
    }

    /** Nhân viên sửa giảm số tiền khách đã trả của đơn số 1 (để bỏ túi phần chênh). */
    private static void staffCannotReducePayment() {
        String staff = api.token("0900000004", "nhanvien123");
        String paid = api.call("GET", "/api/orders/1", staff, null).number("paidAmount").toPlainString();
        ApiClient.Reply r = api.call("PATCH", "/api/orders/1/payment", staff,
                "{\"paidAmount\":0,\"expectedPaidAmount\":" + paid + ",\"note\":\"thử sửa giảm\"}");
        api.check("Nhân viên sửa giảm số tiền khách đã trả", "403 PAYMENT_DECREASE_FORBIDDEN", r.status() + " " + r.text("code"));
    }

    // =====================================================================
    // DÒ PIN, DÒ MẬT KHẨU
    // =====================================================================

    /**
     * Dò PIN 12 lần, dùng cả ba mẹo để được đếm lại từ đầu: đổi cookie, xen một lần PIN đúng của chính mình, đăng nhập lại.
     *
     * App đếm theo NGƯỜI BỊ DÒ chứ không theo máy, nên mẹo nào cũng vô ích: sau 5 lần là khoá.
     */
    private static void guessPin(TestAccount attacker, TestAccount victim) {
        String token = api.token(attacker.phone(), PASSWORD);
        int compared = 0;   // số lần app chịu so PIN
        for (int i = 0; i < 12; i++) {
            String cookie = "refresh_token=cookie-bia-" + i;
            if (i % 3 == 1) {
                switchTo(attacker, PIN, token, cookie);   // xen một lần PIN đúng của mình
            } else if (i % 3 == 2) {
                token = api.token(attacker.phone(), PASSWORD);   // đăng nhập lại lấy vé mới
            }
            if (switchTo(victim, "50" + (10 + i), token, cookie).text("code").equals("PIN_INVALID")) {
                compared++;
            }
        }
        String rightPin = switchTo(victim, PIN, token, "").text("code");
        api.check("Dò PIN 12 lần, xen đủ ba mẹo đổi cookie, xen PIN đúng của mình, đăng nhập lại",
                "chỉ 5 lần được so PIN, đang khoá thì PIN đúng cũng không vào (PIN_BLOCKED)",
                "chỉ " + compared + " lần được so PIN, đang khoá thì PIN đúng cũng không vào (" + rightPin + ")");
    }

    /** Gửi 40 PIN khác nhau cùng một lúc, hi vọng lọt qua trước khi app kịp đếm. */
    private static void guessPinAllAtOnce(TestAccount attacker, TestAccount victim) throws Exception {
        String token = api.token(attacker.phone(), PASSWORD);
        List<ApiClient.Reply> r = api.together(40, i -> switchTo(victim, "60" + (10 + i), token, ""));
        long compared = r.stream().filter(x -> x.text("code").equals("PIN_INVALID")).count();
        api.check("Gửi 40 PIN khác nhau cùng một lúc", "không quá 5 lần được so PIN",
                compared <= 5 ? "không quá 5 lần được so PIN" : compared + " lần được so PIN");
    }

    /** Dò mật khẩu 7 lần, rồi giả vờ là máy khác bằng header X-Forwarded-For. */
    private static void guessPassword(TestAccount victim) {
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            codes.add(api.login(victim.phone(), "doan-" + i).text("code"));
        }
        long tried = codes.stream().filter(c -> c.equals("BAD_CREDENTIALS")).count();
        // X-Forwarded-For là header ghi "địa chỉ thật của khách", ai cũng tự viết được. App không được tin header này bừa bãi.
        String fake = api.send("POST", "/api/auth/login", null, "{\"phone\":\"" + victim.phone() + "\",\"password\":\"x\"}",
                "Content-Type", "application/json", "X-Forwarded-For", "9.9.9.9").text("code");
        api.check("Dò mật khẩu 7 lần, rồi bịa địa chỉ máy khác để thử tiếp",
                "5 lần được thử rồi khoá, bịa địa chỉ vẫn bị khoá (LOGIN_BLOCKED)",
                tried + " lần được thử rồi khoá, bịa địa chỉ vẫn bị khoá (" + fake + ")");
    }

    // =====================================================================
    // VÉ VÀO CỬA (ACCESS TOKEN)
    // =====================================================================

    /**
     * Tự làm vé giả để vào bằng tên của Bố.
     *
     * Vé gồm ba phần nối nhau bằng dấu chấm: loại chữ ký, nội dung (id tài khoản), chữ ký. Ai cũng đọc và sửa được phần nội dung,
     * nhưng chữ ký thì chỉ máy chủ làm ra được vì cần chuỗi bí mật JWT_SECRET. Nội dung khác đi thì chữ ký không khớp nữa.
     */
    private static void forgedTokens(TestAccount attacker) throws Exception {
        String real = api.token(attacker.phone(), PASSWORD);
        String[] ticket = real.split("\\.");   // cắt ở dấu chấm
        String content = new String(Base64.getUrlDecoder().decode(ticket[1]), StandardCharsets.UTF_8);
        // Id tài khoản của Bố, lấy từ danh sách đổi người (ai đăng nhập rồi cũng xem được danh sách này).
        String ownerId = api.call("GET", "/api/auth/me", owner, null).text("userId");
        String asOwner = encode(content.replace(attacker.id(), ownerId));
        // Hai điều kiện để phép thử có ý nghĩa: vé thật thì phải vào được, và vé giả phải mang đúng id của Bố.
        // Thiếu bước này thì có khi "bị từ chối" chỉ vì chương trình thử viết sai.
        if (!api.call("GET", "/api/auth/me", real, null).ok() || ownerId.isEmpty() || !content.contains(attacker.id())) {
            throw new IllegalStateException("Không chuẩn bị được vé để thử");
        }

        Map<String, String> fakes = new LinkedHashMap<>();
        fakes.put("sửa id, giữ chữ ký cũ", ticket[0] + "." + asOwner + "." + ticket[2]);
        fakes.put("ghi là 'không cần chữ ký'", encode("{\"alg\":\"none\"}") + "." + asOwner + ".");
        fakes.put("tự ký bằng chuỗi bí mật bịa", signWithWrongKey(asOwner));
        fakes.put("chữ linh tinh", "abc.def.ghi");

        List<String> accepted = new ArrayList<>();
        for (Map.Entry<String, String> f : fakes.entrySet()) {
            if (api.call("GET", "/api/auth/me", f.getValue(), null).status() != 401) {
                accepted.add(f.getKey());
            }
        }
        api.check("Dùng 4 kiểu vé giả để vào bằng tên của Bố", "4 kiểu, 0 kiểu lọt qua []",
                fakes.size() + " kiểu, " + accepted.size() + " kiểu lọt qua " + accepted);

        boolean leaks = content.contains("phone") || content.contains("role") || content.contains(attacker.phone());
        api.check("Đọc nội dung vé xem có lộ SĐT, vai trò không", "không lộ", leaks ? "có lộ: " + content : "không lộ");
    }

    /** ADMIN đặt lại mật khẩu cho một người đang đăng nhập (ví dụ người đó mất điện thoại). Máy cũ phải bị thoát ngay. */
    private static void resetPasswordKillsOldSessions(TestAccount victim) {
        ApiClient.Reply session = api.login(victim.phone(), PASSWORD);
        String oldTicket = session.text("access_token");
        int before = api.call("GET", "/api/auth/me", oldTicket, null).status();
        int renewBefore = api.send("POST", "/api/auth/refresh", null, null, "Cookie", session.cookie()).status();
        api.call("POST", "/api/admin/users/" + victim.id() + "/reset-password", admin, "{\"newPassword\":\"" + PASSWORD + " moi\"}");
        int after = api.call("GET", "/api/auth/me", oldTicket, null).status();
        int renew = api.send("POST", "/api/auth/refresh", null, null, "Cookie", session.cookie()).status();
        api.check("Đặt lại mật khẩu thì máy đang đăng nhập bị thoát ngay",
                "trước: vé 200, đổi vé bằng cookie 200; sau: vé 401, đổi vé bằng cookie 401",
                "trước: vé " + before + ", đổi vé bằng cookie " + renewBefore + "; sau: vé " + after + ", đổi vé bằng cookie " + renew);
    }

    /** ADMIN khoá tài khoản đang dùng: người đó phải bị đẩy ra ở thao tác kế tiếp, không đợi hết 15 phút. */
    private static void lockedAccountIsKickedOut(TestAccount someone) {
        String token = api.token(someone.phone(), PASSWORD);
        int before = api.call("GET", "/api/products", token, null).status();
        api.call("PUT", "/api/admin/users/" + someone.id(), admin, "{\"active\":false}");
        ApiClient.Reply after = api.call("GET", "/api/products", token, null);
        api.check("Khoá tài khoản của người đang dùng app", "trước: 200, sau: 401 ACCOUNT_DISABLED",
                "trước: " + before + ", sau: " + after.status() + " " + after.text("code"));
    }

    // =====================================================================
    // DỮ LIỆU GỬI LÊN
    // =====================================================================

    /** Đặt mật khẩu và PIN dễ đoán. */
    private static void weakSecrets(TestAccount someone) {
        int refused = 0;
        // Ngắn quá, dãy số liền nhau, một chữ lặp lại, chứa SĐT của chính mình.
        for (String p : List.of("1234567", "12345678", "aaaaaaaa", someone.phone() + "x")) {
            if (api.call("POST", "/api/admin/users/" + someone.id() + "/reset-password", admin,
                    "{\"newPassword\":\"" + p + "\"}").text("code").equals("PASSWORD_WEAK")) {
                refused++;
            }
        }
        for (String p : List.of("1111", "1234")) {
            if (api.call("POST", "/api/admin/users/" + someone.id() + "/reset-pin", admin,
                    "{\"newPin\":\"" + p + "\"}").text("code").equals("PIN_WEAK")) {
                refused++;
            }
        }
        api.check("Đặt 4 mật khẩu và 2 PIN dễ đoán", "6 lần bị từ chối", refused + " lần bị từ chối");
    }

    /**
     * Gõ câu lệnh SQL vào ô tìm sản phẩm.
     *
     * App ghép chữ người dùng gõ vào câu SQL bằng tham số (:q), nên chuỗi này chỉ được coi là chữ bình thường để tìm.
     * Nếu ghép chuỗi thẳng vào câu SQL thì ' OR '1'='1 sẽ ra toàn bộ sản phẩm, và DROP TABLE sẽ xoá mất bảng.
     */
    private static void sqlInjection() {
        int found = 0;
        for (String q : List.of("' OR '1'='1", "x' UNION SELECT 1,pw_hashed,3 FROM account -- ", "'; DROP TABLE product; -- ")) {
            String url = "/api/products?q=" + URLEncoder.encode(q, StandardCharsets.UTF_8);
            found += api.call("GET", url, owner, null).numbers("id").size();
        }
        int left = api.call("GET", "/api/products", owner, null).numbers("id").size();
        api.check("Gõ 3 câu SQL vào ô tìm sản phẩm", "tìm ra 0 sản phẩm, bảng product vẫn còn",
                "tìm ra " + found + " sản phẩm, bảng product " + (left > 0 ? "vẫn còn" : "ĐÃ MẤT"));
    }

    /** Gửi một file chữ nhưng đặt tên là anh.jpg và ghi loại là ảnh. */
    private static void fileDisguisedAsImage() {
        // Khung "multipart" là cách trình duyệt gói file để gửi đi: mỗi phần cách nhau bằng một vạch ngăn tự đặt, ở đây là "thu".
        String body = "--thu\r\nContent-Disposition: form-data; name=\"file\"; filename=\"anh.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\nday la file chu, khong phai anh\r\n--thu--\r\n";
        ApiClient.Reply r = api.send("POST", "/api/products/1/image", owner, body, "Content-Type", "multipart/form-data; boundary=thu");
        api.check("Gửi file chữ đổi tên thành anh.jpg", "400 IMAGE_INVALID", r.status() + " " + r.text("code"));
    }

    /** Gửi JSON hỏng: câu trả lời phải là tiếng Việt dễ hiểu, không lộ tên lớp Java hay câu SQL bên trong. */
    private static void errorsDoNotLeak() {
        ApiClient.Reply r = api.call("POST", "/api/orders", owner, "{\"items\": hỏng");
        boolean leaks = r.body().contains("Exception") || r.body().contains("com.thesis") || r.body().contains("SQL");
        api.check("Gửi dữ liệu hỏng, xem câu báo lỗi có lộ chi tiết kỹ thuật không", "400, không lộ",
                r.status() + ", " + (leaks ? "có lộ: " + r.body() : "không lộ"));
    }

    /** Ba header dặn trình duyệt: chỉ chạy script của trang này, không đoán loại file, không cho trang khác nhúng vào khung. */
    private static void securityHeaders() throws Exception {
        String csp = api.header("/login.html", "Content-Security-Policy");
        String sniff = api.header("/login.html", "X-Content-Type-Options");
        String frame = api.header("/login.html", "X-Frame-Options");
        int have = (csp.contains("script-src 'self'") ? 1 : 0) + (sniff.equals("nosniff") ? 1 : 0) + (frame.equals("DENY") ? 1 : 0);
        api.check("Header bảo mật trên trang đăng nhập", "có 3/3", "có " + have + "/3");
    }

    /** Những lần dò ở trên phải để lại dấu vết cho chủ quán xem, và nhật ký không được ghi mật khẩu hay PIN. */
    private static void activityLogRemembers() {
        String log = api.call("GET", "/api/activity", owner, null).body();
        List<String> missing = new ArrayList<>();
        for (String action : List.of("PIN_BLOCKED", "LOGIN_BLOCKED", "PASSWORD_RESET")) {
            if (!log.contains(action)) {
                missing.add(action);
            }
        }
        boolean secret = log.contains(PASSWORD) || log.contains("\"" + PIN + "\"") || log.contains("$2a$");
        api.check("Chủ quán mở nhật ký", "thấy lần khoá PIN, khoá đăng nhập, đặt lại mật khẩu; không có mật khẩu trong đó",
                (missing.isEmpty() ? "thấy lần khoá PIN, khoá đăng nhập, đặt lại mật khẩu" : "thiếu " + missing)
                        + (secret ? "; CÓ mật khẩu trong đó" : "; không có mật khẩu trong đó"));
    }

    // =====================================================================
    // HÀM PHỤ
    // =====================================================================

    /** ADMIN tạo một tài khoản NHÂN VIÊN để thử. Tên và SĐT có số ngẫu nhiên để chạy nhiều lần không trùng. */
    private static TestAccount createStaff(String name) {
        // nanoTime() là một con số luôn tăng; %08d: viết đủ 8 chữ số, thiếu thì thêm số 0 ở đầu.
        String number = String.format("%08d", System.nanoTime() / 1000 % 100_000_000);
        String phone = "09" + number;
        ApiClient.Reply r = api.call("POST", "/api/admin/users", admin, "{\"phone\":\"" + phone + "\",\"displayName\":\"" + name + " "
                + number + "\",\"role\":\"STAFF\",\"password\":\"" + PASSWORD + "\",\"pin\":\"" + PIN + "\"}");
        if (!r.ok()) {
            throw new IllegalStateException("Không tạo được tài khoản thử: " + r.body());
        }
        return new TestAccount(r.text("id"), phone);
    }

    /** Gọi chức năng "Đổi người" với một PIN. */
    private static ApiClient.Reply switchTo(TestAccount who, String pin, String token, String cookie) {
        return api.send("POST", "/api/auth/switch", token, "{\"userId\":\"" + who.id() + "\",\"pin\":\"" + pin + "\"}",
                "Content-Type", "application/json", "Cookie", cookie);
    }

    /** Đổi chữ sang Base64 kiểu dùng trong địa chỉ web, đúng dạng của ba phần trong vé. */
    private static String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    /** Ký vé bằng một chuỗi bí mật tự bịa. Máy chủ ký bằng JWT_SECRET của nó nên hai chữ ký không thể giống nhau. */
    private static String signWithWrongKey(String content) throws Exception {
        String unsigned = encode("{\"alg\":\"HS256\"}") + "." + content;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("chuoi-bi-mat-tu-bia-dai-hon-32-ky-tu".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return unsigned + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(unsigned.getBytes(StandardCharsets.UTF_8)));
    }
}
