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
import com.thesis.backend.service.seller.SellerService;
import com.thesis.backend.shared.encrypt.Encrypt;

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
    private final AccountService service = new AccountService(repo, sellerService);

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
                new CreateAccountRequest("0900000005", "Nhân viên B", Role.STAFF, "matkhau123", "5555"));

        assertThat(r.role()).isEqualTo(Role.STAFF);
        assertThat(r.sellerId()).isEqualTo(7L);
        assertThat(r.hasPin()).isTrue();
        // verify(...): kiểm tra hàm đã được gọi đúng 1 lần với tham số này
        verify(sellerService).createSeller("Nhân viên B");

        // ArgumentCaptor: "bắt" đối tượng đã truyền vào save(...) để kiểm tra mật khẩu / PIN đã được BĂM.
        ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getRoleCode()).isEqualTo("001");
        assertThat(saved.getValue().getPwHashed()).isNotEqualTo("matkhau123");
        assertThat(Encrypt.matches("matkhau123", saved.getValue().getPwHashed())).isTrue();
        assertThat(Encrypt.matches("5555", saved.getValue().getPinHashed())).isTrue();
    }

    @Test
    void staffWithoutPinIsRejected() {
        when(repo.existsByPhone("0900000006")).thenReturn(false);
        assertThatThrownBy(() -> service.createAccount(
                new CreateAccountRequest("0900000006", "X", Role.STAFF, "matkhau123", null)))
                .hasMessageContaining("PIN");
    }

    @Test
    void duplicatePhoneIsRejected() {
        when(repo.existsByPhone("0900000002")).thenReturn(true);
        assertThatThrownBy(() -> service.createAccount(
                new CreateAccountRequest("0900000002", "Mẹ 2", Role.OWNER, "matkhau123", "1234")))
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
}
