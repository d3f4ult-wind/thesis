package com.thesis.backend.repository.seller;

import com.thesis.backend.entity.seller.Seller;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY bảng seller. (Giải thích repository: xem repository/account/AccountRepository.)
 */
public interface SellerRepository extends JpaRepository<Seller, Long> {

    /**
     * Danh sách người bán còn làm, sắp theo id tăng dần.
     * Spring tự sinh từ tên hàm: SELECT * FROM seller WHERE active = true ORDER BY id ASC
     */
    List<Seller> findByActiveTrueOrderByIdAsc();

    /** Đã có người bán tên này chưa (tên là UNIQUE trong bảng seller). */
    boolean existsByName(String name);
}
