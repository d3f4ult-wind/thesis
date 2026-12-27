package com.thesis.backend.service.auth;

import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.exception.ApiException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * BỘ ĐẾM SỐ LẦN THỬ SAI (25/12/2026) – chống dò mật khẩu và dò mã PIN.
 *
 * Dùng chung cho 3 chỗ: đăng nhập bằng mật khẩu, đổi người bằng PIN, nhập lại mật khẩu hiện tại khi đổi mật khẩu.
 * Cách dùng luôn theo thứ tự:
 *   limiter.begin(ô đếm);                 // TRƯỚC khi so mật khẩu: xin một lượt thử; hết lượt thì ném lỗi 429
 *   nếu SAI  -> limiter.failed(ô đếm);    // sai đủ số lần thì bắt đầu khoá
 *   nếu ĐÚNG -> limiter.refund / resetCount / clear(ô đếm)
 *
 * Tại sao phải đếm TRƯỚC khi so, không phải sau khi biết sai? So một mật khẩu BCrypt mất khoảng 0,3 giây. Nếu kẻ dò gửi
 * 100 yêu cầu cùng một lúc thì cả 100 đều kịp so xong trước khi bộ đếm tăng tới 5. Đếm trước thì từ yêu cầu thứ 6 đã bị chặn.
 *
 * Khoá lâu dần: lần đầu khoá 5 phút, nếu trong 24 giờ lại bị khoá nữa thì 15 phút, 1 giờ, rồi 24 giờ.
 * Nhờ vậy PIN 4 số (10.000 khả năng) mỗi ngày chỉ thử được khoảng 20 số, trung bình mất hơn nửa năm mới trúng.
 *
 * Các con số nằm trong bộ nhớ (CacheService), khởi động lại máy chủ thì đếm lại từ đầu.
 */
@Service
@RequiredArgsConstructor
public class AttemptLimiter {

    /** Thời gian khoá = blockMinutes × hệ số: lần khoá thứ nhất ×1, thứ hai ×3, thứ ba ×12, từ lần thứ tư ×288 (5 phút -> 24 giờ). */
    private static final int[] BLOCK_STEPS = {1, 3, 12, 288};

    /** Các lần khoá trong khoảng này được cộng dồn để khoá lâu hơn. */
    private static final Duration ESCALATE_WINDOW = Duration.ofHours(24);

    private final CacheService _cacheService;

    /**
     * Một luật giới hạn.
     *
     * Ví dụ: new Rule("pin", 5, Duration.ofHours(24), 5, "PIN_BLOCKED", "Sai PIN nhiều lần. Thử lại sau %s.")
     *        -> sai 5 lần liên tiếp thì khoá 5 phút, trả lỗi 429 mã PIN_BLOCKED, câu báo "... Thử lại sau 5 phút."
     *
     * @param name         tên ngắn, là phần đầu của khoá trong bộ nhớ đệm (các luật không lẫn vào nhau)
     * @param max          sai tối đa bao nhiêu lần
     * @param window       đếm trong khoảng thời gian bao lâu
     * @param blockMinutes lần đầu khoá mấy phút
     * @param code         mã lỗi trả cho giao diện
     * @param message      câu báo; chỗ %s được thay bằng thời gian còn phải chờ
     */
    public record Rule(String name, int max, Duration window, int blockMinutes, String code, String message) {
    }

    /**
     * Một Ô ĐẾM = một luật + đếm cho ai. Ví dụ: new Counter(luật PIN, id của Mẹ) là ô đếm số lần sai PIN của Mẹ.
     *
     * @param key id tài khoản, SĐT, địa chỉ máy… tuỳ luật
     */
    public record Counter(Rule rule, String key) {
        /** Khoá trong bộ nhớ đệm, ví dụ of("attempt_count") -> "attempt_count:pin:00000000-...-0002". */
        private String of(String prefix) {
            return prefix + ":" + rule.name() + ":" + key;
        }
    }

    /**
     * Xin một lượt thử ở một hoặc nhiều ô đếm. Gọi TRƯỚC khi so mật khẩu / PIN.
     *
     * @param counters "Counter..." nghĩa là truyền bao nhiêu ô đếm cũng được: begin(a) hoặc begin(a, b, c)
     * @throws ApiException 429 nếu một ô đang bị khoá, hoặc số lượt đang so dở đã đủ mức tối đa
     */
    public void begin(Counter... counters) {
        // Bước 1: có ô nào đang bị khoá không? Có thì từ chối ngay (kể cả khi mật khẩu đúng) và KHÔNG tăng ô nào,
        // nếu không thì người đang bị khoá bấm thử liên tục sẽ làm đầy luôn các ô khác.
        for (Counter c : counters) {
            if (_cacheService.get(c.of(CacheKey.ATTEMPT_BLOCKED)) != null) {
                throw blocked(c);
            }
        }
        // Bước 2: tăng từng ô. increment không bị chen ngang, nên 100 yêu cầu cùng lúc nhận 100 số khác nhau.
        for (Counter c : counters) {
            if (_cacheService.increment(c.of(CacheKey.ATTEMPT_COUNT), 1, c.rule().window()) > c.rule().max()) {
                throw blocked(c);
            }
        }
    }

    /**
     * Ghi nhận lượt vừa xin là SAI. Ô nào đủ số lần thì bắt đầu khoá.
     *
     * @return true nếu ĐÚNG LÚC NÀY có ô vừa chuyển sang bị khoá (để người gọi ghi nhật ký một lần)
     */
    // synchronized: mỗi lúc chỉ MỘT yêu cầu được chạy hàm này, yêu cầu khác đứng chờ. Không có nó thì 5 lượt sai kết thúc cùng
    // lúc đều thấy "đủ 5 lần" và cùng khoá, một lần dò bị tính thành mấy lần khoá. Hàm chạy rất nhanh nên chờ không đáng kể.
    public synchronized boolean failed(Counter... counters) {
        boolean justBlocked = false;
        for (Counter c : counters) {
            // Integer (chữ I hoa) có thể null khi bộ đếm vừa bị xoá ở một yêu cầu khác.
            Integer count = _cacheService.get(c.of(CacheKey.ATTEMPT_COUNT));
            if (count == null || count < c.rule().max()) {
                continue;   // chưa đủ số lần -> xét ô tiếp theo
            }
            // Đủ số lần: đây là lần khoá thứ mấy trong 24 giờ -> chọn thời gian khoá tương ứng.
            int times = _cacheService.increment(c.of(CacheKey.ATTEMPT_LEVEL), 1, ESCALATE_WINDOW);
            int step = BLOCK_STEPS[Math.min(times, BLOCK_STEPS.length) - 1];
            _cacheService.set(c.of(CacheKey.ATTEMPT_BLOCKED), Boolean.TRUE,
                    Duration.ofMinutes((long) c.rule().blockMinutes() * step));
            _cacheService.delete(c.of(CacheKey.ATTEMPT_COUNT));   // hết thời gian khoá thì đếm lại từ 0
            justBlocked = true;
        }
        return justBlocked;
    }

    /** Lượt vừa xin là ĐÚNG: trả lại lượt đó (lượt đúng không tính), các lần sai trước vẫn giữ. */
    public void refund(Counter c) {
        _cacheService.increment(c.of(CacheKey.ATTEMPT_COUNT), -1, c.rule().window());
    }

    /** ĐÚNG và muốn đếm lại từ 0. Bậc khoá (5 phút, 15 phút…) vẫn giữ trong 24 giờ. */
    public void resetCount(Counter c) {
        _cacheService.delete(c.of(CacheKey.ATTEMPT_COUNT));
    }

    /** Xoá sạch: bộ đếm, bậc khoá và cả khoá đang có. Dùng khi đã chứng minh được là chính chủ (đăng nhập đúng mật khẩu). */
    public void clear(Counter c) {
        _cacheService.delete(c.of(CacheKey.ATTEMPT_COUNT));
        _cacheService.delete(c.of(CacheKey.ATTEMPT_LEVEL));
        _cacheService.delete(c.of(CacheKey.ATTEMPT_BLOCKED));
    }

    /**
     * Xoá sạch MỌI ô có khoá bắt đầu bằng c.key().
     * Ví dụ: ADMIN vừa đặt lại mật khẩu cho 0900000002 -> bỏ khoá ở mọi máy: clearPrefix(new Counter(luật, "0900000002|")).
     */
    public void clearPrefix(Counter c) {
        _cacheService.deleteByPrefix(c.of(CacheKey.ATTEMPT_COUNT));
        _cacheService.deleteByPrefix(c.of(CacheKey.ATTEMPT_LEVEL));
        _cacheService.deleteByPrefix(c.of(CacheKey.ATTEMPT_BLOCKED));
    }

    /** Tạo lỗi 429 kèm thời gian còn phải chờ. 429 Too Many Requests = "gửi quá nhiều lần". */
    private ApiException blocked(Counter c) {
        Duration left = _cacheService.timeLeft(c.of(CacheKey.ATTEMPT_BLOCKED));
        // Làm tròn lên: còn 61 giây thì báo 2 phút. Chưa có khoá (các lượt đang so dở) thì báo thời gian khoá tối thiểu.
        long minutes = left == null ? c.rule().blockMinutes() : Math.max(1, (left.toSeconds() + 59) / 60);
        String wait = minutes < 120 ? minutes + " phút" : Math.round(minutes / 60.0) + " giờ";
        // String.format: thay %s trong câu báo bằng thời gian chờ.
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, c.rule().code(), String.format(c.rule().message(), wait));
    }
}
