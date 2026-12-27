package com.thesis.backend.middleware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.thesis.backend.service.errorlog.ErrorLogService;
import java.io.IOException;
import java.net.SocketException;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

/** UNIT TEST: bộ bắt lỗi chung – lỗi thật phải tới được người dùng, không bị nuốt mất (25/12/2026). */
class GlobalExceptionHandlerTest {

    private final ErrorLogService errorLog = mock(ErrorLogService.class);
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(errorLog);

    /**
     * MySQL rớt kết nối giữa lúc lưu đơn. Câu lỗi cũng là "Broken pipe" giống lúc người dùng tắt trình duyệt, nên bản cũ bỏ qua
     * và trả về một phản hồi rỗng: màn hình tưởng đã lưu xong. Giờ phải trả 500 kèm mã lỗi và ghi vào nhật ký lỗi.
     */
    @Test
    void lostDatabaseConnectionIsReported() {
        when(errorLog.record(any(), any())).thenReturn("E-7K3M9Q");
        SQLException mysql = new SQLException("Communications link failure", new SocketException("Broken pipe"));

        ResponseEntity<ProblemDetail> res = handler.handleAllExceptions(
                new DataAccessResourceFailureException("Không nối được CSDL", mysql), new MockHttpServletRequest());

        assertThat(res).isNotNull();
        assertThat(res.getStatusCode().value()).isEqualTo(500);
        assertThat(res.getBody().getDetail()).contains("E-7K3M9Q").doesNotContain("link failure");   // không lộ chi tiết kỹ thuật
        assertThat(res.getBody().getProperties()).containsEntry("code", "INTERNAL_ERROR");
    }

    /** Người dùng tắt tab khi trang đang tải: không phải lỗi, không ghi nhật ký. */
    @Test
    void closedBrowserIsIgnored() {
        assertThat(handler.handleAllExceptions(new IOException("Broken pipe"), new MockHttpServletRequest())).isNull();
        verify(errorLog, never()).record(any(), any());
    }

    /** Hai lần bấm lưu của cùng một giỏ chạy đúng cùng lúc: MySQL chặn cái sau, người dùng thấy câu dễ hiểu chứ không phải câu SQL. */
    @Test
    void duplicateSaveAtTheSameMomentIsExplained() {
        var e = new DataIntegrityViolationException("lỗi lưu",
                new SQLException("Duplicate entry '3f2a9c1e' for key 'sales_order.uk_sales_order_client_request'"));
        ResponseEntity<ProblemDetail> res = handler.handleIntegrity(e);
        assertThat(res.getStatusCode().value()).isEqualTo(409);
        assertThat(res.getBody().getProperties()).containsEntry("code", "DUPLICATE_REQUEST");
        assertThat(res.getBody().getDetail()).doesNotContain("sales_order");
    }
}
