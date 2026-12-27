import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PHẦN DÙNG CHUNG của hai chương trình thử trong thư mục tools/ (thêm 26/12/2026).
 *
 * File này không chạy một mình. ThuDongThoi.java và ThuBaoMat.java gọi nó để: đăng nhập, gửi yêu cầu tới app đang chạy,
 * bắn nhiều yêu cầu cùng một lúc, so kết quả rồi in ĐẠT / HỎNG.
 *
 * Tại sao không viết thành test trong backend/src/test? Test ở đó chạy riêng từng lớp, không có MySQL thật. Còn "hai người
 * cùng bán cái cuối cùng" chỉ thử được khi app thật đang chạy với MySQL thật, vì việc xếp hàng chờ nhau là do MySQL làm.
 *
 * Tại sao không dùng thư viện đọc JSON? Để chạy được bằng đúng một lệnh "java tools\ThuDongThoi.java", không phải tải thêm gì.
 * Từ Java 22, lệnh "java TênFile.java" tự tìm và biên dịch các file khác nằm cùng thư mục, nên hai chương trình kia gọi được file này.
 */
// final: không cho lớp khác kế thừa. Không ghi "public" vì chỉ các file cùng thư mục dùng.
final class ApiClient {

    /** Địa chỉ app, ví dụ "http://localhost:8080". */
    private final String base;

    /** Đối tượng gửi yêu cầu HTTP có sẵn trong Java. HTTP/1.1 để mỗi yêu cầu đi một đường riêng, giống nhiều máy khác nhau. */
    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5)).build();

    /** Số lần so khớp ĐẠT và tổng số lần so, để in dòng tổng kết cuối chương trình. */
    private int passed;
    private int total;

    ApiClient(String base) {
        this.base = base;
    }

    // =====================================================================
    // CÂU TRẢ LỜI CỦA MÁY CHỦ
    // =====================================================================

    /**
     * Một câu trả lời của máy chủ.
     *
     * record: kiểu lớp chỉ để chứa dữ liệu, Java tự viết sẵn hàm đọc từng phần: reply.status(), reply.body(), reply.cookie().
     *
     * @param status mã HTTP: 200 là được, 401 chưa đăng nhập, 403 không có quyền, 409 trùng hoặc số liệu đã cũ…
     * @param body   nội dung JSON dạng chữ, ví dụ {"id":12,"code":"HD261226-00012",...}
     * @param cookie cookie máy chủ gửi về (chỉ có lúc đăng nhập), "" nếu không có
     */
    record Reply(int status, String body, String cookie) {

        /** true nếu máy chủ làm được việc (mã 200 tới 299). */
        boolean ok() {
            return status >= 200 && status < 300;
        }

        /**
         * Lấy một trường CHỮ đầu tiên có tên này trong JSON.
         *
         * Ví dụ: body = {"code":"PIN_INVALID","detail":"PIN không đúng"} thì text("code") = "PIN_INVALID"
         *
         * @return giá trị, hoặc "" nếu không có trường đó
         */
        String text(String field) {
            // Pattern là một mẫu chữ để dò. Mẫu này đọc là: "tên trường", dấu hai chấm, rồi một đoạn nằm trong cặp nháy kép.
            // Dấu ngoặc tròn (...) đánh dấu phần muốn lấy ra, m.group(1) là phần trong ngoặc thứ nhất.
            Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(body);
            return m.find() ? m.group(1) : "";
        }

        /** Lấy trường SỐ đầu tiên có tên này. BigDecimal: kiểu số chính xác, dùng cho tiền và số lượng. */
        BigDecimal number(String field) {
            List<BigDecimal> all = numbers(field);
            return all.isEmpty() ? null : all.get(0);
        }

        /** Lấy MỌI trường số có tên này, ví dụ cột quantityChange của cả danh sách sổ kho. */
        List<BigDecimal> numbers(String field) {
            Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)").matcher(body);
            List<BigDecimal> out = new ArrayList<>();
            while (m.find()) {                       // find(): dò tới chỗ khớp tiếp theo, hết thì trả false
                out.add(new BigDecimal(m.group(1)));
            }
            return out;
        }
    }

    // =====================================================================
    // GỬI YÊU CẦU
    // =====================================================================

    /**
     * Gửi một yêu cầu tới app.
     *
     * Ví dụ: call("POST", "/api/orders", token, "{\"items\":[...]}")
     *
     * @param method GET, POST, PUT, PATCH, DELETE
     * @param path   đường dẫn API, ví dụ "/api/products"
     * @param token  vé vào cửa (access token) lấy lúc đăng nhập; null = gửi như người chưa đăng nhập
     * @param json   nội dung gửi kèm; null = không gửi gì
     * @throws RuntimeException khi không gửi được (app chưa chạy, đứt mạng)
     */
    Reply call(String method, String path, String token, String json) {
        // "Kiểu... tên" ở hàm send bên dưới nhận bao nhiêu cặp header cũng được, ở đây không có header thêm nào.
        return send(method, path, token, json, "Content-Type", "application/json");
    }

    /**
     * Như call nhưng tự chọn thêm header, dùng khi cần giả làm kẻ xấu (cookie bịa, header bịa).
     *
     * @param headers các cặp tên – giá trị viết liền nhau: "Cookie", "refresh_token=bia", "X-Forwarded-For", "9.9.9.9"
     */
    Reply send(String method, String path, String token, String body, String... headers) {
        HttpRequest.BodyPublisher content = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(60)).method(method, content);
        if (headers.length > 0) {
            b.headers(headers);
        }
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        try {
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            // Header Set-Cookie dạng "refresh_token=abc; Path=...; HttpOnly", chỉ cần phần trước dấu chấm phẩy đầu tiên.
            String cookie = r.headers().firstValue("Set-Cookie").map(c -> c.split(";")[0]).orElse("");
            return new Reply(r.statusCode(), r.body(), cookie);
        } catch (Exception e) {
            // Lỗi hay gặp nhất: quên mở app. ConnectException = gõ cửa mà không ai trả lời.
            String why = e instanceof ConnectException ? "không có app nào đang chạy ở địa chỉ này" : e.toString();
            throw new RuntimeException("Không gửi được " + method + " " + base + path + ": " + why, e);
        }
    }

    /** Lấy danh sách header của một địa chỉ, dùng để xem máy chủ có gửi các header bảo mật không. */
    String header(String path, String name) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path)).build();
        return http.send(req, HttpResponse.BodyHandlers.discarding()).headers().firstValue(name).orElse("");
    }

    /** Đăng nhập, trả nguyên câu trả lời (có access_token trong body và cookie). */
    Reply login(String phone, String password) {
        return call("POST", "/api/auth/login", null,
                "{\"phone\":\"" + phone + "\",\"password\":\"" + password + "\"}");
    }

    /**
     * Đăng nhập và chỉ lấy vé vào cửa.
     *
     * @throws IllegalStateException nếu đăng nhập không được (ví dụ mật khẩu demo đã bị đổi)
     */
    String token(String phone, String password) {
        Reply r = login(phone, password);
        if (!r.ok()) {
            throw new IllegalStateException("Không đăng nhập được " + phone + ": " + r.text("detail"));
        }
        return r.text("access_token");
    }

    /**
     * Chặn chạy nhầm lên dữ liệu thật: chỉ đi tiếp khi app đang ở chế độ demo.
     *
     * Địa chỉ /api/auth/demo-accounts chỉ trả danh sách tài khoản mẫu khi chạy demo, chạy thật thì trả danh sách rỗng "[]".
     */
    void requireDemoMode() {
        Reply r = call("GET", "/api/auth/demo-accounts", null, null);
        if (!r.body().contains("0900000001")) {
            throw new IllegalStateException("App ở " + base + " không chạy ở chế độ demo. "
                    + "Dừng lại để không ghi dữ liệu thử vào dữ liệu thật của quán.");
        }
    }

    // =====================================================================
    // BẮN CÙNG LÚC
    // =====================================================================

    /** Một việc cần làm: nhận số thứ tự 0, 1, 2… và trả về câu trả lời của máy chủ. */
    // @FunctionalInterface: interface có đúng một hàm, nên viết gọn được bằng mũi tên: i -> api.call(...)
    @FunctionalInterface
    interface Job {
        Reply run(int index);
    }

    /**
     * Làm một việc nhiều lần CÙNG MỘT LÚC, giống nhiều máy cùng bấm nút.
     *
     * Ví dụ: together(10, i -> call("POST", "/api/orders", token, order)) là 10 máy cùng bấm lưu đơn.
     *
     * Cách làm: mỗi lần là một luồng (thread) riêng. Cho mọi luồng đứng chờ ở vạch xuất phát, rồi hô một tiếng để cùng chạy.
     * Không có bước chờ thì luồng đầu có thể đã xong trước khi luồng cuối bắt đầu, và như vậy chưa phải là "cùng lúc".
     *
     * @return câu trả lời của từng lần, theo đúng thứ tự 0, 1, 2…
     */
    List<Reply> together(int times, Job job) throws Exception {
        // CountDownLatch: cái then cửa. await() là đứng chờ, countDown() là mở cửa cho tất cả cùng đi.
        CountDownLatch startLine = new CountDownLatch(1);
        // try (...) { }: ra khỏi khối này thì tự đóng "pool", không phải nhớ đóng tay.
        // newVirtualThreadPerTaskExecutor: mỗi việc một luồng ảo, nhẹ, tạo hàng trăm cái cũng không sao.
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Reply>> running = new ArrayList<>();   // Future: tờ phiếu hẹn, lát nữa quay lại lấy kết quả
            for (int i = 0; i < times; i++) {
                int index = i;   // hàm mũi tên chỉ được dùng biến không đổi giá trị, nên chép i ra một biến riêng
                running.add(pool.submit(() -> {
                    startLine.await();
                    return job.run(index);
                }));
            }
            startLine.countDown();   // hô xuất phát
            List<Reply> replies = new ArrayList<>();
            for (Future<Reply> f : running) {
                replies.add(f.get());   // get(): đợi luồng đó xong rồi lấy kết quả
            }
            return replies;
        }
    }

    // =====================================================================
    // IN KẾT QUẢ
    // =====================================================================

    /** So kết quả thật với kết quả phải có rồi in ĐẠT / HỎNG. */
    void check(String title, String expected, String actual) {
        total++;
        boolean same = expected.equals(actual);
        if (same) {
            passed++;
        }
        System.out.println();
        System.out.println(total + ". " + title);
        System.out.println("   " + (same ? "ĐẠT " : "HỎNG") + "  " + actual);
        if (!same) {
            System.out.println("         đáng lẽ: " + expected);
        }
    }

    /** In dòng tổng kết. Có mục HỎNG thì chương trình kết thúc với mã 1 (để script khác biết là chưa đạt). */
    void summary() {
        System.out.println();
        System.out.println("KẾT QUẢ: " + passed + "/" + total + " ĐẠT");
        if (passed < total) {
            System.exit(1);
        }
    }

    /**
     * Cho cửa sổ lệnh của Windows hiện đúng tiếng Việt.
     *
     * Cửa sổ lệnh thường để bảng mã cũ, chữ "ĐẠT" hiện thành ký tự lạ. Lệnh "chcp 65001" đổi cửa sổ sang UTF-8,
     * rồi chương trình cũng in ra bằng UTF-8 cho khớp. Không đổi được thì thôi, chương trình vẫn chạy.
     */
    static void useVietnameseConsole() {
        try {
            if (System.getProperty("os.name").startsWith("Windows")) {
                // inheritIO(): lệnh con dùng chung cửa sổ với chương trình này, nên đổi bảng mã có tác dụng ở đây luôn.
                new ProcessBuilder("cmd", "/c", "chcp 65001 > nul").inheritIO().start().waitFor();
            }
        } catch (Exception ignored) {
            // cố ý bỏ qua: chỉ ảnh hưởng cách hiện chữ
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }
}
