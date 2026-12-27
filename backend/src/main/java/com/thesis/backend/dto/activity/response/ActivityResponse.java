package com.thesis.backend.dto.activity.response;

import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.activity.ActivityLog;
import java.time.LocalDateTime;

/**
 * Một dòng nhật ký thao tác trả cho giao diện (25/12/2026).
 *
 * Ví dụ JSON: {"id":12,"createdAt":"2026-12-25T10:02:31","actorName":"Mẹ","action":"PAYMENT_COLLECT",
 *              "actionLabel":"Thu thêm tiền","refType":"SALES_ORDER","refId":"146","refLabel":"HD261225-00146",
 *              "detail":"Khách đã trả 200.000 đ → 300.000 đ","ipAddress":"192.168.1.7"}
 *
 * @param actionLabel tên tiếng Việt của việc đã làm – gửi kèm để giao diện không phải tự giữ một bảng dịch riêng
 */
public record ActivityResponse(Long id, LocalDateTime createdAt, String actorName, ActivityAction action, String actionLabel,
                               String refType, String refId, String refLabel, String detail, String ipAddress) {

    /** Đổi entity -> DTO. */
    public static ActivityResponse from(ActivityLog a) {
        return new ActivityResponse(a.getId(), a.getCreatedAt(), a.getActorName(), a.getAction(), a.getAction().label(),
                a.getRefType(), a.getRefId(), a.getRefLabel(), a.getDetail(), a.getIpAddress());
    }
}
