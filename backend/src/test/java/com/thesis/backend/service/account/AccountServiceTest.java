package com.thesis.backend.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.thesis.backend.dto.account.request.CreateAccountRequest;
import com.thesis.backend.dto.account.request.UpdateAccountRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.auth.AttemptLimiter;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.seller.SellerService;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.exception.ApiException;

import tools.jackson.databind.json.JsonMapper;

/**
 * UNIT TEST: quy tắc quản lý tài khoản của ADMIN (D15) – AccountService.
 * Chuyển từ auth/AccountServiceTest của bản gốc: giữ đủ 5 ca, đổi sang API mới
 * (id UUID, SĐT thay tên đăng nhập, vai trò lưu mã bit, băm bằng Encrypt của bộ khung).
 * Không cần CSDL: repository và SellerService là mock (đối tượng giả của thư viện Mockito).
 */
class AccountServiceTest {
    // mock(X.class): tạo đối tượng giả – mọi hàm trả giá trị rỗng / null trừ khi khai báo bằng when(...).
    private final AccountRepository repo = mock(AccountRepository.class);
    private final SellerService sellerService = mock(SellerService.class);
    // AttemptLimiter và CacheService dùng đối tượng THẬT để thử luôn việc khoá khi sai mật khẩu hiện tại nhiều lần.
    private final AttemptLimiter limiter = new AttemptLimiter(new CacheService(JsonMapper.builder().build()));
    private final AccountService service = new AccountService(repo, sellerService, limiter, mock(ActivityLogService.class));

    /** Tạo nhanh một tài khoản đang hoạt động. */
    private static Account account(UUID id, Role role) {
        return Account.builder().id(id).phone("0900000009").displayName("Người thử")
                .roleCode(role.code()).pwHashed("x").isActive(true).build();
    }

    @Test
    void createStaffAlsoCreatesSellerAndHashesSecrets() {
        when(repo.existsByPhone("0900000005")).thenReturn(false);
        when(sellerService.createSeller("Nhân viên B")).thenReturn(7L);
        // save(x) trả về chính x: thenAnswer(inv -> inv.getArgument(0))
        when(repo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountResponse r = service.createAccount(
                new CreateAccountRequest("0900000005", "Nhân viên B", Role.STAFF, "meo muop 1970", "2580"));

        assertThat(r.role()).isEqualTo(Role.STAFF);
        assertThat(r.sellerId()).isEqualTo(7L);
        assertThat(r.hasPin()).isTrue();
        // verify(...): kiểm tra hàm đã được gọi đúng 1 lần với tham số này
        verify(sellerService).createSeller("Nhân viên B");

        // ArgumentCaptor: "bắt" đối tượng đã truyền vào save(...) để kiểm tra mật khẩu / PIN đã được BĂM.
        ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getRoleCode()).isEqualTo("001");
        assertThat(saved.getValue().getPwHashed()).isNotEqualTo("meo muop 1970");
        assertThat(Encrypt.matches("meo muop 1970", saved.getValue().getPwHashed())).isTrue();
        assertThat(Encrypt.matches("2580", saved.getValue().getPinHashed())).isTrue();
    }

    @Test
    void staffWithoutPinIsRejected() {
        when(repo.existsByPhone("0900000006")).thenReturn(false);
        assertThatThrownBy(() -> service.createAccount(
                new CreateAccountRequest("0900000006", "X", Role.STAFF, "meo muop 1970", null)))
                .hasMessageContaining("PIN");
    }

    @Test
    void duplicatePhoneIsRejected() {
        when(repo.existsByPhone("0900000002")).thenReturn(true);
        assertThatThrownBy(() -> service.createAccount(
                new CreateAccountRequest("0900000002", "Mẹ 2", Role.OWNER, "meo muop 1970", "2580")))
                .hasMessageContaining("đã có người dùng");
    }

    @Test
    void cannotPromoteToAdmin() {
        UUID staffId = UUID.randomUUID();
        when(repo.findById(staffId)).thenReturn(Optional.of(account(staffId, Role.STAFF)));
        assertThatThrownBy(() -> service.updateAccount(staffId, new UpdateAccountRequest(null, Role.ADMIN, null),
                UUID.randomUUID()))
                .hasMessageContaining("ADMIN");
    }

    @Test
    void cannotDeactivateSelf() {
        UUID adminId = UUID.randomUUID();
        when(repo.findById(adminId)).thenReturn(Optional.of(account(adminId, Role.ADMIN)));
        assertThatThrownBy(() -> service.updateAccount(adminId, new UpdateAccountRequest(null, null, false), adminId))
                .hasMessageContaining("tự khoá");
    }

    // ===================== thêm 25/12/2026 (design/NHAT_KY_SUA_LOI.md, phần 2) =====================

    /** Mật khẩu ngắn, phổ biến, trùng SĐT hoặc PIN dễ đoán đều bị từ chối khi tạo tài khoản. */
    @Test
    void weakPasswordOrPinIsRejected() {
        // Mỗi phần tử: mật khẩu, PIN, mã lỗi mong đợi.
        String[][] cases = {{"1234567", "2580", "PASSWORD_WEAK"}, {"12345678", "2580", "PASSWORD_WEAK"},
                {"MatKhau123", "2580", "PASSWORD_WEAK"}, {"0900000005", "2580", "PASSWORD_WEAK"},
                {"meo muop 1970", "1111", "PIN_WEAK"}, {"meo muop 1970", "4321", "PIN_WEAK"}};
        for (String[] c : cases) {
            assertThatThrownBy(() -> service.createAccount(
                    new CreateAccountRequest("0900000005", "Nhân viên B", Role.STAFF, c[0], c[1])))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).as(c[0] + " / " + c[1]).isEqualTo(c[2]));
        }
    }

    /** Đổi mật khẩu -> số phiên bản đăng nhập tăng 1, nên token đang nằm trên các máy khác hết dùng được. */
    @Test
    void changingPasswordRevokesOtherSessions() {
        UUID id = UUID.randomUUID();
        Account a = account(id, Role.OWNER);
        a.setPwHashed(Encrypt.encode("mat khau cu 1"));
        when(repo.findById(id)).thenReturn(Optional.of(a));

        service.changeOwnPassword(id, "mat khau cu 1", "mat khau moi 2");

        assertThat(a.getSessionVersion()).isEqualTo(1);
        assertThat(Encrypt.matches("mat khau moi 2", a.getPwHashed())).isTrue();
    }

    /** Nhập sai mật khẩu hiện tại 5 lần thì bị khoá, lần thứ 6 nhập đúng cũng chưa đổi được. */
    @Test
    void currentPasswordCannotBeGuessedForever() {
        UUID id = UUID.randomUUID();
        Account a = account(id, Role.OWNER);
        a.setPwHashed(Encrypt.encode("mat khau cu 1"));
        when(repo.findById(id)).thenReturn(Optional.of(a));

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.changeOwnPassword(id, "doan mo", "mat khau moi 2"))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("WRONG_PASSWORD"));
        }
        assertThatThrownBy(() -> service.changeOwnPassword(id, "mat khau cu 1", "mat khau moi 2"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("PASSWORD_CHECK_BLOCKED"));
    }

    /** Khoá tài khoản -> đăng xuất khỏi mọi máy luôn. */
    @Test
    void lockingAccountRevokesSessions() {
        UUID staffId = UUID.randomUUID();
        Account staff = account(staffId, Role.STAFF);
        when(repo.findById(staffId)).thenReturn(Optional.of(staff));
        service.updateAccount(staffId, new UpdateAccountRequest(null, null, false), UUID.randomUUID());
        assertThat(staff.active()).isFalse();
        assertThat(staff.getSessionVersion()).isEqualTo(1);
    }
}
