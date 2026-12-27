package com.thesis.backend.repository.activity;

import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.activity.ActivityLog;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY nhật ký thao tác. Chỉ ActivityLogService dùng, và chỉ dùng để GHI THÊM và ĐỌC.
 */
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    /**
     * Nhật ký trong khoảng thời gian, chỉ lấy các loại việc cho phép, mới nhất lên đầu.
     * Spring tự đổi tên hàm thành câu SQL:
     *   where action in (...) and created_at >= ? and created_at < ? order by id desc limit ?
     *
     * @param actions các loại việc người xem được phép thấy
     * @param limit   Limit.of(200) = lấy tối đa 200 dòng
     */
    List<ActivityLog> findByActionInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByIdDesc(
            Collection<ActivityAction> actions, LocalDateTime from, LocalDateTime to, Limit limit);

    /** Nhật ký của MỘT đối tượng (ví dụ một đơn hàng), cũ trước mới sau. */
    List<ActivityLog> findByRefTypeAndRefIdOrderByIdAsc(String refType, String refId, Limit limit);
}
