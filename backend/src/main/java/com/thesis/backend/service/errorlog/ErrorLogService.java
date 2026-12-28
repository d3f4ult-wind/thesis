package com.thesis.backend.service.errorlog;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.errorlog.request.ErrorLogResolveRequest;
import com.thesis.backend.dto.errorlog.response.ErrorLogResponse;
import com.thesis.backend.entity.errorlog.ErrorLog;
import com.thesis.backend.mapper.errorlog.ErrorLogMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.errorlog.ErrorLogRepository;
import com.thesis.backend.service.account.AdminService.AdminServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

/**
 * NHẬT KÝ LỖI HỆ THỐNG, cho quản trị viên.
 *
 * Người dùng chỉ thấy câu "Hãy báo quản trị viên mã lỗi E-7K2M9P", không thấy chi tiết kỹ thuật
 * (lộ ra thì kẻ xấu biết app chạy bằng gì). Quản trị viên tìm mã đó ở đây là thấy hỏng ở dòng nào.
 */
@Service
@RequiredArgsConstructor
public class ErrorLogService {
    private final ErrorLogRepository _errorLogRepository;
    private final AccountRepository _accountRepository;
    private final ErrorLogMapper _errorLogMapper;

    @Transactional(readOnly = true)
    public PagedResponse<ErrorLogResponse> search(UserHeader user, TableFilterRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Pageable pageable = SpecificationBuilder.toPageable(request, ErrorLogFilterConfig.CONFIG);
        Page<ErrorLog> page = _errorLogRepository.findAll(
                SpecificationBuilder.build(request, ErrorLogFilterConfig.CONFIG), pageable);
        return PagedResponse.of(page, _errorLogMapper::toResponses);
    }

    @Transactional
    public ErrorLogResponse updateResolved(UserHeader user, UUID errorLogId, ErrorLogResolveRequest request) {
        AdminServiceExtension.checkAdmin(user);

        ErrorLog errorLog = _errorLogRepository.findById(errorLogId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        ErrorMessage.ERROR_LOG_NOT_FOUND));
        errorLog.setResolvedAt(request.getIsResolved() ? OffsetDateTime.now() : null);

        return _errorLogMapper.toResponse(errorLog);
    }

    /**
     * Ghi một lỗi bất ngờ.
     *
     * REQUIRES_NEW = mở một gói lệnh RIÊNG. Lý do: gói lệnh của việc đang làm bị huỷ vì lỗi, ghi chung gói đó thì
     * dòng nhật ký lỗi cũng mất theo.
     *
     * @param accountId id người đang dùng, chưa đăng nhập thì null
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void create(String code, UUID accountId, String method, String path, Exception exception) {
        _errorLogRepository.save(ErrorLog.builder()
                .code(code)
                .account(accountId == null ? null : _accountRepository.findById(accountId).orElse(null))
                .method(ErrorLogServiceExtension.cut(method, 10))
                .path(ErrorLogServiceExtension.cut(path, 255))
                .errorType(ErrorLogServiceExtension.cut(exception.getClass().getName(), 255))
                .message(ErrorLogServiceExtension.cut(exception.getMessage(), 1000))
                .stackTrace(ErrorLogServiceExtension.cut(ErrorLogServiceExtension.toStackTrace(exception), 20_000))
                .build());
    }

    public static class ErrorLogServiceExtension {
        /** Bỏ các chữ dễ nghe nhầm qua điện thoại: 0 và O, 1 và I và L. */
        private static final String CODE_CHARACTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
        private static final int CODE_LENGTH = 6;
        private static final SecureRandom RANDOM = new SecureRandom();

        private ErrorLogServiceExtension() {
        }

        /** Sinh mã lỗi ngẫu nhiên, ví dụ E-7K2M9P. */
        public static String createCode() {
            StringBuilder code = new StringBuilder("E-");
            for (int i = 0; i < CODE_LENGTH; i++) {
                code.append(CODE_CHARACTERS.charAt(RANDOM.nextInt(CODE_CHARACTERS.length())));
            }
            return code.toString();
        }

        public static String toStackTrace(Exception exception) {
            StringWriter writer = new StringWriter();
            exception.printStackTrace(new PrintWriter(writer));
            return writer.toString();
        }

        public static String cut(String value, int maxLength) {
            return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
        }
    }
}
