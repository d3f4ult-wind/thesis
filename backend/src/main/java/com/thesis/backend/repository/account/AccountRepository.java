package com.thesis.backend.repository.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.account.Account;

/**
 * Truy cập bảng account (thay AppUserRepository của dự án gốc).
 *
 * Spring Data tự viết câu SQL từ TÊN hàm, ví dụ:
 *   findByPhone("0900000002")                 -> SELECT * FROM account WHERE phone = ?
 *   countByRoleCodeAndIsActiveTrue("100")     -> SELECT COUNT(*) FROM account WHERE role_code = '100' AND is_active = TRUE
 * (Thuộc tính Java tên isActive -> trong tên hàm viết IsActive.)
 */
public interface AccountRepository extends JpaRepository<Account, UUID> {

    /** Tìm theo số điện thoại đăng nhập (bộ khung). */
    Optional<Account> findByPhone(String phone);

    /** SĐT đã có người dùng chưa (tạo tài khoản mới). */
    boolean existsByPhone(String phone);

    /**
     * Danh sách cho ADMIN, cũ trước mới sau. UUID không có thứ tự nên xếp theo thời điểm tạo,
     * trùng thời điểm (ví dụ các tài khoản demo tạo trong cùng một migration) thì xếp theo SĐT.
     */
    List<Account> findAllByOrderByCreatedAtAscPhoneAsc();

    /** Đếm tài khoản đang hoạt động theo vai trò – dùng chặn khoá ADMIN cuối cùng. */
    long countByRoleCodeAndIsActiveTrue(String roleCode);

    /**
     * Người có thể đổi sang bằng PIN: đang hoạt động, KHÔNG phải vai trò truyền vào (ADMIN), đã đặt PIN.
     * Ví dụ: findByIsActiveTrueAndRoleCodeNotAndPinHashedIsNotNullOrderByCreatedAtAscPhoneAsc("100").
     */
    List<Account> findByIsActiveTrueAndRoleCodeNotAndPinHashedIsNotNullOrderByCreatedAtAscPhoneAsc(String roleCode);
}
