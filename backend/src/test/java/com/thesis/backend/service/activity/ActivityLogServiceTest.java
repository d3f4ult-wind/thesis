package com.thesis.backend.service.activity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.activity.ActivityLog;
import com.thesis.backend.repository.activity.ActivityLogRepository;
import com.thesis.backend.shared.controller.UserHeader;
import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** UNIT TEST: nhật ký thao tác – ghi đúng người làm, và quản trị viên không xem được chuyện mua bán (25/12/2026). */
class ActivityLogServiceTest {

    private final ActivityLogRepository repo = mock(ActivityLogRepository.class);
    private final ActivityLogService service = new ActivityLogService(repo);

    /** @AfterEach: chạy sau mỗi hàm test. Xoá "người đang đăng nhập" để không lẫn sang test khác. */
    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsWhoDidIt() {
        UUID motherId = UUID.randomUUID();
        UserHeader mother = UserHeader.builder().id(motherId.toString()).displayName("Mẹ").build();
        // Giả việc JwtAuthFilter đã nhận ra người đăng nhập.
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(mother, null));

        service.record(ActivityAction.ORDER_CANCEL, ActivityLogService.REF_ORDER, 7L, "HD261225-00007", "Tổng đơn 500.000 đ");

        // ArgumentCaptor: "bắt" lại đối tượng đã được truyền vào save(...) để kiểm tra từng trường.
        ArgumentCaptor<ActivityLog> saved = ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getActorName()).isEqualTo("Mẹ");
        assertThat(saved.getValue().getAccountId()).isEqualTo(motherId);
        assertThat(saved.getValue().getRefId()).isEqualTo("7");
    }

    /** Chi tiết dài quá cột CSDL thì cắt bớt. Nếu không cắt, việc chính (thu tiền) sẽ hỏng chỉ vì dòng nhật ký quá dài. */
    @Test
    void longTextIsCutToFitTheColumn() {
        service.record(ActivityAction.STOCK_ADJUST, ActivityLogService.REF_PRODUCT, 1L, "A".repeat(300), "B".repeat(900));
        ArgumentCaptor<ActivityLog> saved = ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getRefLabel()).hasSize(200);
        assertThat(saved.getValue().getDetail()).hasSize(500);
    }

    /** Quyết định D15: quản trị viên lo tài khoản, không được xem doanh thu, đơn hàng của cửa hàng. */
    @Test
    @SuppressWarnings("unchecked")   // ArgumentCaptor không giữ được kiểu bên trong Collection, dòng này tắt cảnh báo đó
    void adminOnlySeesAccountEvents() {
        service.list(null, null, true);
        ArgumentCaptor<Collection<ActivityAction>> actions = ArgumentCaptor.forClass(Collection.class);
        verify(repo).findByActionInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByIdDesc(
                actions.capture(), any(), any(), any());
        assertThat(actions.getValue()).isNotEmpty().allMatch(a -> a.group() == ActivityAction.Group.ACCOUNT)
                .doesNotContain(ActivityAction.PAYMENT_COLLECT, ActivityAction.ORDER_CANCEL, ActivityAction.PRICE_CHANGE);
    }

    @Test
    void reversedRangeIsRejected() {
        assertThatThrownBy(() -> service.list(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1), false))
                .hasMessageContaining("không được trước");
    }
}
