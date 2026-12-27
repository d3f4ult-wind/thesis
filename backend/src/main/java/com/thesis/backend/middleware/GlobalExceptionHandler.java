package com.thesis.backend.middleware;

import com.thesis.backend.service.catalog.ProductImageService;
import com.thesis.backend.service.errorlog.ErrorLogService;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.FieldLabels;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BỘ BẮT LỖI CHUNG (D22): đổi MỌI lỗi xảy ra trong các API thành JSON cùng một khuôn – ProblemDetail (RFC 7807)
 * của bộ khung, ví dụ {"status":400,"detail":"Số lượng: phải lớn hơn 0","code":"VALIDATION_ERROR",
 * "details":{"quantity":"phải lớn hơn 0"},"traceId":"a1b2c3d4"} –
 * với thông báo TIẾNG VIỆT dễ hiểu, để:
 *   - người dùng biết mình nhập sai ở đâu (thay vì "Lỗi 400" khó hiểu);
 *   - ứng dụng KHÔNG BAO GIỜ "sập" vì một lỗi: lỗi chỉ làm hỏng đúng yêu cầu đó, các yêu cầu khác vẫn chạy;
 *   - lỗi BẤT NGỜ (lỗi lập trình, mất CSDL…) được GHI LẠI vào nhật ký lỗi kèm mã ngắn (E-XXXXXX)
 *     để quản trị viên xem ở trang Quản trị → "Nhật ký lỗi".
 *
 * Bảng các loại lỗi (đọc từ trên xuống – Spring chọn hàm khớp loại lỗi CỤ THỂ nhất):
 *   ApiException (lỗi nghiệp vụ do ta ném)          -> mã HTTP + code của lỗi đó
 *   Dữ liệu sai ràng buộc (@NotNull, @Positive…)    -> 400 VALIDATION_ERROR (chỉ rõ trường nào)
 *   JSON sai kiểu (gõ chữ vào ô số, enum lạ…)        -> 400 INVALID_FORMAT
 *   Tham số URL sai kiểu / thiếu                     -> 400 INVALID_PARAM / MISSING_PARAM
 *   Trùng dữ liệu / vượt giới hạn cột CSDL          -> 409 DATA_CONFLICT / 400 VALUE_OUT_OF_RANGE
 *   Hai người sửa cùng lúc (khoá dữ liệu)          -> 409 CONCURRENT_UPDATE
 *   Chưa đăng nhập / hết phiên / tài khoản bị khoá -> 401 UNAUTHORIZED / ACCOUNT_DISABLED
 *   Không đủ quyền                                   -> 403 FORBIDDEN
 *   Sai method / sai kiểu nội dung / sai đường dẫn  -> 405 / 415 / 404
 *   MỌI LỖI KHÁC (bất ngờ)                           -> 500 INTERNAL_ERROR + ghi nhật ký + mã lỗi
 */
// @Slf4j (Lombok): tự tạo biến "log" để ghi nhật ký, dùng: log.warn("...", giá_trị).
@Slf4j
// @RestControllerAdvice: báo Spring "class này áp dụng cho MỌI controller".
// "extends BaseController" (bộ khung): dùng chung hàm handleException để dựng ProblemDetail + traceId + ghi log.
// Mỗi hàm bên dưới chỉ việc chọn mã HTTP, code và câu tiếng Việt rồi gọi problem(...) (cuối file).
// Chuyển từ middleware/GlobalExceptionHandler của bản gốc – REFACTOR.md R13.
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends BaseController {

    private final ErrorLogService _errorLogService;

    // ================================================================== lỗi nghiệp vụ

    /**
     * Lỗi nghiệp vụ do chính ứng dụng ném ra (ApiException và lớp con như InsufficientStockException).
     *
     * Ví dụ: ApiException.notFound("Sản phẩm", 99)
     *   -> HTTP 404 {"code":"NOT_FOUND","message":"Sản phẩm không tồn tại: 99","details":null}
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(ApiException e) {
        // BaseController.handleException (bộ khung) đọc status / code / details của ApiException.
        return handleException(e);
    }

    // ================================================================== dữ liệu đầu vào sai

    /**
     * Body JSON vi phạm ràng buộc trong DTO (@NotBlank, @Positive, @Digits…) – khi tham số có @Valid.
     *
     * Ví dụ: gửi đơn có số lượng 0
     *   -> 400 {"code":"VALIDATION_ERROR",
     *           "message":"Dòng 1 – Số lượng: phải lớn hơn 0",
     *           "details":{"items[0].quantity":"phải lớn hơn 0"}}
     * details giữ tên trường kỹ thuật để frontend tô đỏ đúng ô.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException e) {
        // Bước 1: Gom "tên trường -> lý do"; mỗi trường chỉ lấy lỗi đầu tiên (putIfAbsent).
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> errors.putIfAbsent(f.getField(), f.getDefaultMessage()));
        // Lỗi gắn với cả đối tượng (không gắn trường cụ thể) – hiếm, nhưng không bỏ sót.
        e.getBindingResult().getGlobalErrors()
                .forEach(g -> errors.putIfAbsent(g.getObjectName(), g.getDefaultMessage()));
        return validationResponse(errors, e);
    }

    /**
     * Tham số trên URL vi phạm ràng buộc (ví dụ @Min trên @RequestParam) – Spring 6.1+.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> handleMethodValidation(HandlerMethodValidationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getParameterValidationResults().forEach(r -> {
            String name = r.getMethodParameter().getParameterName();
            r.getResolvableErrors().forEach(err -> errors.putIfAbsent(name, err.getDefaultMessage()));
        });
        return validationResponse(errors, e);
    }

    /** Ràng buộc vi phạm ở tầng service (jakarta.validation) – dự phòng. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraint(ConstraintViolationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> {
            String path = v.getPropertyPath().toString();
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            errors.putIfAbsent(field, v.getMessage());
        });
        return validationResponse(errors, e);
    }

    /**
     * Body không đọc được: JSON hỏng, GÕ CHỮ VÀO Ô SỐ, giá trị không có trong danh sách (enum)…
     *
     * Ví dụ: {"items":[{"productId":11,"quantity":"ba mươi"}]}
     *   -> 400 {"code":"INVALID_FORMAT","message":"Dòng 1 – Số lượng: phải là số (giá trị nhận được: \"ba mươi\")",
     *           "details":{"items[0].quantity":"phải là số"}}
     * Ví dụ: {"paymentMethod":"BITCOIN"}
     *   -> 400 "Hình thức thanh toán: giá trị \"BITCOIN\" không hợp lệ (chỉ nhận: CASH, TRANSFER)"
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException e) {
        Throwable cause = e.getCause();
        // "instanceof X x": vừa kiểm tra kiểu vừa ép kiểu sang biến x (Java 16+).
        if (cause instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
            String field = jsonPath(mie.getPath());
            String reason = describeMismatch(mie);
            Map<String, String> details = Map.of(field, reason);
            return problem(HttpStatus.BAD_REQUEST, "INVALID_FORMAT",
                    FieldLabels.label(field) + ": " + reason + receivedValue(mie), details, e);
        }
        if (cause instanceof JacksonException) {
            return problem(HttpStatus.BAD_REQUEST, "INVALID_FORMAT",
                    "Dữ liệu gửi lên không đúng định dạng JSON", null, e);
        }
        return problem(HttpStatus.BAD_REQUEST, "INVALID_FORMAT",
                "Thiếu dữ liệu gửi lên hoặc dữ liệu không đọc được", null, e);
    }

    /**
     * Tham số URL sai kiểu. Ví dụ: /api/orders?from=2026-13-01 hoặc /api/products/abc
     *   -> 400 {"code":"INVALID_PARAM","message":"Từ ngày: giá trị \"2026-13-01\" không hợp lệ"}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        String hint = "";
        Class<?> type = e.getRequiredType();
        if (type != null && type.isEnum()) {
            hint = " (chỉ nhận: " + enumValues(type) + ")";
        } else if (type != null && type.getSimpleName().startsWith("Local")) {
            hint = " (định dạng ngày: YYYY-MM-DD)";
        } else if (type != null && Number.class.isAssignableFrom(type) || type == int.class || type == long.class) {
            hint = " (phải là số)";
        }
        return problem(HttpStatus.BAD_REQUEST, "INVALID_PARAM",
                FieldLabels.label(e.getName()) + ": giá trị \"" + e.getValue() + "\" không hợp lệ" + hint,
                Map.of(e.getName(), "không hợp lệ"), e);
    }

    /** Thiếu tham số bắt buộc trên URL. Ví dụ: /api/reports/revenue không có ?from= */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> handleMissingParam(MissingServletRequestParameterException e) {
        return problem(HttpStatus.BAD_REQUEST, "MISSING_PARAM",
                "Thiếu tham số bắt buộc: " + FieldLabels.label(e.getParameterName()),
                Map.of(e.getParameterName(), "không được để trống"), e);
    }

    // ================================================================== CSDL

    /**
     * Vi phạm ràng buộc CSDL: trùng giá trị UNIQUE, khoá ngoại, giá trị vượt giới hạn cột…
     * (phần lớn đã được service kiểm tra trước; đây là lớp bảo vệ cuối).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException e) {
        String msg = String.valueOf(e.getMostSpecificCause().getMessage());
        log.warn("Vi phạm ràng buộc dữ liệu: {}", msg);
        String lower = msg.toLowerCase();
        // (25/12/2026) Trùng MÃ LẦN BẤM LƯU (V0006): hai yêu cầu của cùng một giỏ hàng chạy đúng cùng lúc, cái đầu vừa lưu xong.
        // MySQL ghi tên ràng buộc trong câu lỗi, ví dụ: Duplicate entry '3f2a...' for key 'sales_order.uk_sales_order_client_request'.
        if (lower.contains("client_request")) {
            return problem(HttpStatus.CONFLICT, "DUPLICATE_REQUEST",
                    "Lần bấm trước vừa được lưu. Bấm lưu lại một lần nữa để xem kết quả (không tạo thêm bản mới).", null, e);
        }
        if (lower.contains("duplicate")) {
            return problem(HttpStatus.CONFLICT, "DATA_CONFLICT",
                    "Dữ liệu bị trùng: tên hoặc mã này đã tồn tại (có thể đang bị ẩn)", null, e);
        }
        if (lower.contains("out of range") || lower.contains("too long") || lower.contains("truncat")) {
            return problem(HttpStatus.BAD_REQUEST, "VALUE_OUT_OF_RANGE",
                    "Giá trị quá lớn hoặc quá dài so với giới hạn cho phép", null, e);
        }
        if (lower.contains("foreign key")) {
            return problem(HttpStatus.CONFLICT, "DATA_IN_USE",
                    "Dữ liệu đang được sử dụng ở nơi khác nên không thể thực hiện", null, e);
        }
        return problem(HttpStatus.CONFLICT, "DATA_CONFLICT",
                "Dữ liệu không hợp lệ hoặc xung đột với dữ liệu đã có", null, e);
    }

    /**
     * Hai người cùng sửa một dữ liệu đúng lúc (khoá dòng chờ quá lâu, deadlock…).
     * ConcurrencyFailureException là lớp cha của PessimisticLockingFailureException,
     * CannotAcquireLockException, ObjectOptimisticLockingFailureException.
     */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcurrency(ConcurrencyFailureException e) {
        log.warn("Xung đột cập nhật đồng thời: {}", e.getMessage());
        return problem(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                "Dữ liệu vừa được người khác thay đổi. Vui lòng tải lại trang rồi thử lại.", null, e);
    }

    // ================================================================== HTTP / quyền

    /**
     * CHƯA ĐĂNG NHẬP / phiên hết hạn (thêm khi refactor – REFACTOR.md R10, R13).
     * Spring Security (config/SecurityConfig) và middleware/JwtAuthFilter chuyển lỗi sang đây.
     *   - DisabledException (tài khoản vừa bị khoá)   -> 401 ACCOUNT_DISABLED: frontend chuyển login.html?disabled
     *   - còn lại (không có / sai / hết hạn token)     -> 401 UNAUTHORIZED: frontend thử /api/auth/refresh một lần
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException e) {
        if (e instanceof DisabledException) {
            return problem(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", ErrorMessage.AUTH_ACCOUNT_DISABLED_NOW, null, e);
        }
        return problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ErrorMessage.AUTH_UNAUTHORIZED, null, e);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException e) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Bạn không có quyền thực hiện chức năng này", null, e);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethod(HttpRequestMethodNotSupportedException e) {
        return problem(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Đường dẫn này không hỗ trợ phương thức " + e.getMethod(), null, e);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Dữ liệu phải gửi dạng JSON (Content-Type: application/json)", null, e);
    }

    /**
     * (21/12/2026 – D24) File gửi lên vượt giới hạn spring.servlet.multipart.max-file-size (2 MB) – thường là ảnh sản phẩm
     * chưa được trình duyệt thu nhỏ. Trả 413 kèm câu tiếng Việt, KHÔNG ghi vào nhật ký lỗi (không phải lỗi hệ thống).
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> handleMaxUpload(MaxUploadSizeExceededException e) {
        return problem(HttpStatus.CONTENT_TOO_LARGE, "IMAGE_TOO_LARGE", ProductImageService.MSG_TOO_LARGE, null, e);
    }

    /** Đường dẫn không tồn tại (ví dụ /api/khong-co). */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoResource(NoResourceFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "NOT_FOUND",
                "Không tìm thấy đường dẫn: /" + e.getResourcePath(), null, e);
    }

    // ================================================================== lỗi bất ngờ

    /**
     * MỌI LỖI CÒN LẠI (không lường trước): lỗi lập trình (NullPointerException…), mất kết nối CSDL…
     *
     * Ứng dụng KHÔNG sập: chỉ yêu cầu này thất bại (transaction của nó tự rollback, dữ liệu không lưu dở),
     * người dùng nhận thông báo kèm mã lỗi; lỗi được ghi vào nhật ký để quản trị viên xử lý.
     *
     * Ví dụ: -> 500 {"code":"INTERNAL_ERROR",
     *                "message":"Đã xảy ra lỗi hệ thống (mã E-7K3M9Q). Lỗi đã được ghi lại cho quản trị viên...",
     *                "details":{"errorCode":"E-7K3M9Q"}}
     * Không trả về chi tiết kỹ thuật (tên class, câu SQL) cho người dùng – tránh lộ thông tin.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAllExceptions(Exception e, HttpServletRequest request) {
        // Trình duyệt đóng kết nối giữa chừng (tắt tab khi đang tải): không phải lỗi của ứng dụng, bỏ qua.
        if (isClientAbort(e)) {
            log.debug("Client ngắt kết nối: {}", e.getMessage());
            return null;
        }
        // Các lỗi HTTP 4xx chuẩn khác của Spring (ví dụ thiếu header, sai đường dẫn biến) – không phải lỗi hệ thống.
        // "ErrorResponse": giao diện chung của các lỗi web Spring có sẵn mã HTTP.
        if (e instanceof ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            return problem(er.getStatusCode(), "BAD_REQUEST",
                    "Yêu cầu không hợp lệ", null, e);
        }
        // Ghi nhật ký lỗi (bảng error_log) -> nhận mã ngắn, ví dụ "E-7K3M9Q".
        String code = _errorLogService.record(e, request);
        // handleException (bộ khung) ghi log.error kèm traceId và dựng ProblemDetail 500;
        // sau đó thay câu thông báo bằng câu tiếng Việt có mã lỗi (D22) – không lộ chi tiết kỹ thuật.
        ResponseEntity<ProblemDetail> res = handleException(e);
        ProblemDetail body = res.getBody();
        if (body != null) {
            body.setDetail(String.format(ErrorMessage.INTERNAL_ERROR, code));
            body.setProperty("code", "INTERNAL_ERROR");
            body.setProperty("errorCode", code);
            body.setProperty("details", Map.of("errorCode", code));
        }
        return res;
    }

    // ================================================================== tiện ích

    /** Tạo phản hồi VALIDATION_ERROR: message = lỗi đầu tiên kèm tên trường tiếng Việt. */
    private ResponseEntity<ProblemDetail> validationResponse(Map<String, String> errors, Exception e) {
        String message = errors.entrySet().stream().findFirst()
                .map(en -> FieldLabels.label(en.getKey()) + ": " + en.getValue())
                .orElse("Dữ liệu không hợp lệ");
        if (errors.size() > 1) {
            message += " (và " + (errors.size() - 1) + " lỗi khác)";
        }
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, errors, e);
    }

    /**
     * Đường dẫn trường trong JSON, ví dụ [items, 0, quantity] -> "items[0].quantity".
     *
     * Khác bản gốc: Jackson 3 (đi kèm Spring Boot 4) đổi lớp JsonMappingException.Reference thành
     * JacksonException.Reference và đổi tên hàm getFieldName() -> getPropertyName(). Để code biên dịch được
     * bất kể tên nào, ở đây đọc mỗi phần tử như Object và gọi hàm theo TÊN bằng reflection (REFACTOR.md R03).
     */
    // List<?>: danh sách phần tử kiểu bất kỳ (dấu ? = "không quan tâm kiểu cụ thể").
    private static String jsonPath(List<?> path) {
        StringBuilder sb = new StringBuilder();
        for (Object ref : path) {
            String name = refName(ref);
            int index = refIndex(ref);
            if (name != null) {
                if (!sb.isEmpty()) {
                    sb.append('.');
                }
                sb.append(name);
            } else if (index >= 0) {
                sb.append('[').append(index).append(']');
            }
        }
        return sb.toString();
    }

    /** Tên trường của một phần tử đường dẫn JSON (getPropertyName ở Jackson 3, getFieldName ở Jackson 2). */
    private static String refName(Object ref) {
        for (String method : new String[] {"getPropertyName", "getFieldName"}) {
            try {
                // getClass().getMethod(tên).invoke(đối tượng): gọi hàm public không tham số theo tên.
                Object value = ref.getClass().getMethod(method).invoke(ref);
                return value == null ? null : value.toString();
            } catch (ReflectiveOperationException ignored) {
                // không có hàm tên này -> thử tên tiếp theo
            }
        }
        return null;
    }

    /** Vị trí trong mảng của một phần tử đường dẫn JSON (-1 nếu không phải phần tử mảng). */
    private static int refIndex(Object ref) {
        try {
            Object value = ref.getClass().getMethod("getIndex").invoke(ref);
            return value instanceof Integer i ? i : -1;
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    /**
     * Dựng phản hồi lỗi theo khuôn của bộ khung: bọc thành ApiException (giữ lỗi gốc làm "cause")
     * rồi giao cho BaseController.handleException -> ProblemDetail có status, detail, code, details, traceId.
     *
     * @param status  mã HTTP
     * @param code    mã lỗi cố định cho frontend, ví dụ "VALIDATION_ERROR"
     * @param message câu tiếng Việt cho người dùng (thành trường "detail" của JSON)
     * @param details chi tiết kèm theo (có thể null), ví dụ {"quantity":"phải lớn hơn 0"}
     * @param cause   lỗi gốc
     */
    private ResponseEntity<ProblemDetail> problem(HttpStatusCode status, String code, String message, Object details,
                                                  Throwable cause) {
        return handleException(new ApiException(HttpStatus.valueOf(status.value()), code, message, details, cause));
    }

    /** Lý do sai theo kiểu dữ liệu mong đợi. */
    private static String describeMismatch(MismatchedInputException e) {
        Class<?> type = e.getTargetType();
        if (type == null) {
            return "sai định dạng";
        }
        if (type.isEnum()) {
            return "giá trị không hợp lệ (chỉ nhận: " + enumValues(type) + ")";
        }
        if (Number.class.isAssignableFrom(type) || type.isPrimitive() && type != boolean.class) {
            return "phải là số";
        }
        if (type == Boolean.class || type == boolean.class) {
            return "phải là true hoặc false";
        }
        if (type.getSimpleName().startsWith("Local")) {
            return "phải là ngày dạng YYYY-MM-DD";
        }
        if (java.util.Collection.class.isAssignableFrom(type)) {
            return "phải là danh sách";
        }
        return "sai định dạng";
    }

    /** Thêm " (giá trị nhận được: "abc")" nếu biết giá trị sai. */
    private static String receivedValue(MismatchedInputException e) {
        if (e instanceof InvalidFormatException ife && ife.getValue() != null) {
            String v = String.valueOf(ife.getValue());
            return " (giá trị nhận được: \"" + (v.length() > 30 ? v.substring(0, 30) + "…" : v) + "\")";
        }
        return "";
    }

    private static String enumValues(Class<?> enumType) {
        return Arrays.stream(enumType.getEnumConstants()).map(String::valueOf).collect(Collectors.joining(", "));
    }

    /**
     * Lỗi do trình duyệt ngắt kết nối (Tomcat ClientAbortException / "Broken pipe").
     *
     * (25/12/2026) Đứt kết nối tới MySQL cũng mang đúng câu "Broken pipe" / "Connection reset". Bản cũ nhìn thấy câu đó là bỏ qua,
     * nên CSDL rớt giữa lúc lưu đơn thì trình duyệt nhận được một phản hồi rỗng, trông như đã lưu xong. Vì vậy phải xét SQLException
     * trước: đi từ lớp lỗi ngoài vào trong, gặp lỗi CSDL thì đó là lỗi thật, phải ghi nhật ký và báo cho người dùng.
     */
    private static boolean isClientAbort(Throwable e) {
        // Một lỗi thường bọc một lỗi khác bên trong; getCause() lấy lỗi bên trong, tới khi hết (null).
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException) {
                return false;
            }
            String name = t.getClass().getSimpleName();
            String msg = String.valueOf(t.getMessage());
            if (name.equals("ClientAbortException") || name.equals("AsyncRequestNotUsableException")
                    || msg.contains("Broken pipe") || msg.contains("Connection reset by peer")) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
