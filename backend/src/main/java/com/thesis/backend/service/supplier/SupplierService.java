package com.thesis.backend.service.supplier;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.supplier.request.SupplierActiveRequest;
import com.thesis.backend.dto.supplier.request.SupplierRequest;
import com.thesis.backend.dto.supplier.response.SupplierResponse;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.supplier.Supplier;
import com.thesis.backend.mapper.supplier.SupplierMapper;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.supplier.SupplierRepository;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.RequiredArgsConstructor;

/**
 * NHÀ PHÂN PHỐI: danh sách nơi quán lấy hàng.
 *
 * Nhân viên xem được để chọn khi lập phiếu nhập. Thêm, sửa, ngừng hợp tác là việc của chủ.
 */
@Service
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository _supplierRepository;
    private final ShopRepository _shopRepository;
    private final SupplierMapper _supplierMapper;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public List<SupplierResponse> getAll(UserHeader user, UUID shopId) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);

        return _supplierMapper.toResponses(_supplierRepository.findByShopIdOrderByIsActiveDescNameAsc(shopId));
    }

    @Transactional
    public SupplierResponse create(UserHeader user, UUID shopId, SupplierRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Supplier supplier = Supplier.builder().shop(shop).build();
        SupplierServiceExtension.apply(supplier, request);
        supplier = SupplierServiceExtension.save(_supplierRepository, supplier);
        _actionHistoryService.create(user, shop, ETypeReference.SUPPLIER, supplier.getId(), ActionMessage.CREATE,
                SupplierServiceExtension.toHistoryInfo(supplier));

        return _supplierMapper.toResponse(supplier);
    }

    @Transactional
    public SupplierResponse update(UserHeader user, UUID shopId, UUID supplierId, SupplierRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Supplier supplier = SupplierServiceExtension.getSupplier(_supplierRepository, shopId, supplierId);
        String oldInfo = SupplierServiceExtension.toHistoryInfo(supplier);
        SupplierServiceExtension.apply(supplier, request);
        supplier = SupplierServiceExtension.save(_supplierRepository, supplier);
        String newInfo = SupplierServiceExtension.toHistoryInfo(supplier);
        if (!oldInfo.equals(newInfo)) {
            _actionHistoryService.create(user, shop, ETypeReference.SUPPLIER, supplierId, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }

        return _supplierMapper.toResponse(supplier);
    }

    /**
     * Ngừng hợp tác, hoặc hợp tác lại.
     *
     * Ngừng được cả khi còn hàng của họ trong kho: hàng đó vẫn bán bình thường, chỉ không chọn được họ cho phiếu mới.
     *
     * @throws ResponseStatusException 409 khi hợp tác lại mà đang có nhà khác trùng tên
     */
    @Transactional
    public SupplierResponse updateActive(UserHeader user, UUID shopId, UUID supplierId,
            SupplierActiveRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Supplier supplier = SupplierServiceExtension.getSupplier(_supplierRepository, shopId, supplierId);
        if (!supplier.getIsActive().equals(request.getIsActive())) {
            supplier.setIsActive(request.getIsActive());
            supplier = SupplierServiceExtension.save(_supplierRepository, supplier);
            _actionHistoryService.create(user, shop, ETypeReference.SUPPLIER, supplierId,
                    request.getIsActive() ? ActionMessage.ACTIVATE : ActionMessage.DEACTIVATE,
                    SupplierServiceExtension.toHistoryInfo(supplier));
        }

        return _supplierMapper.toResponse(supplier);
    }

    /** Các hàm phụ của SupplierService, phiếu nhập và sản phẩm cũng dùng. */
    public static class SupplierServiceExtension {
        private SupplierServiceExtension() {
        }

        public static Supplier getSupplier(SupplierRepository supplierRepository, UUID shopId, UUID supplierId) {
            return supplierRepository.findByIdAndShopId(supplierId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.SUPPLIER_NOT_FOUND));
        }

        /** Lấy nhà phân phối cho phiếu mới. Để trống thì trả null. Đã ngừng hợp tác thì từ chối. */
        public static Supplier resolveActive(SupplierRepository supplierRepository, UUID shopId, UUID supplierId) {
            return resolve(supplierRepository, shopId, supplierId, null);
        }

        /**
         * Lấy nhà phân phối cho một sản phẩm.
         *
         * Nhà đã ngừng thì không chọn mới được, TRỪ KHI sản phẩm đang gắn đúng nhà đó. Lý do: chủ mở form sửa giá
         * của một món thuộc nhà đã ngừng, bấm Lưu thì phải lưu được và không được làm mất tên nhà phân phối.
         *
         * @param current nhà phân phối hiện tại của sản phẩm, không có thì null
         */
        public static Supplier resolve(SupplierRepository supplierRepository, UUID shopId, UUID supplierId,
                Supplier current) {
            if (supplierId == null) {
                return null;
            }
            Supplier supplier = getSupplier(supplierRepository, shopId, supplierId);
            boolean isCurrent = current != null && current.getId().equals(supplierId);
            if (!supplier.getIsActive() && !isCurrent) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SUPPLIER_INACTIVE);
            }
            return supplier;
        }

        public static void apply(Supplier supplier, SupplierRequest request) {
            supplier.setName(request.getName().trim());
            supplier.setPhone(normalize(request.getPhone()));
            supplier.setAddress(normalize(request.getAddress()));
            supplier.setNote(normalize(request.getNote()));
        }

        /** Lưu và đổi lỗi "trùng tên" của database thành câu báo dễ hiểu. */
        public static Supplier save(SupplierRepository supplierRepository, Supplier supplier) {
            try {
                return supplierRepository.saveAndFlush(supplier);
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SUPPLIER_NAME_EXISTS);
            }
        }

        public static String normalize(String value) {
            return value == null || value.isBlank() ? null : value.trim();
        }

        public static String toHistoryInfo(Supplier supplier) {
            return String.join("\n",
                    "Nhà phân phối: " + supplier.getName(),
                    "SĐT: " + (supplier.getPhone() == null ? "" : supplier.getPhone()),
                    "Địa chỉ: " + (supplier.getAddress() == null ? "" : supplier.getAddress()),
                    "Ghi chú: " + (supplier.getNote() == null ? "" : supplier.getNote()),
                    "Trạng thái: " + (supplier.getIsActive() ? "đang hợp tác" : "đã ngừng"));
        }
    }
}
