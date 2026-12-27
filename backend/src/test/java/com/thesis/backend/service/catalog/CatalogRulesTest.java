package com.thesis.backend.service.catalog;

import com.thesis.backend.dto.catalog.request.ProductRequest;
import com.thesis.backend.entity.catalog.Category;
import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.catalog.Supplier;
import com.thesis.backend.repository.catalog.CategoryRepository;
import com.thesis.backend.repository.catalog.ProductRepository;
import com.thesis.backend.repository.catalog.SupplierRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.inventory.StockLedger;
import com.thesis.backend.shared.exception.ApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST: quy tắc "xoá" danh mục và chọn nhóm / NPP đã ẩn (D23 – rà soát kịch bản xấu 05/12/2026).
 * Không cần CSDL: các repository là mock.
 */
class CatalogRulesTest {

    private final CategoryRepository categoryRepo = mock(CategoryRepository.class);
    private final SupplierRepository supplierRepo = mock(SupplierRepository.class);
    private final ProductRepository productRepo = mock(ProductRepository.class);
    private final CatalogService service =
            new CatalogService(categoryRepo, supplierRepo, productRepo, mock(StockLedger.class), mock(ActivityLogService.class));

    private static Category category(long id, String name, boolean active) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setActive(active);
        return c;
    }

    private static Supplier supplier(long id, String name, boolean active) {
        Supplier s = new Supplier();
        s.setId(id);
        s.setName(name);
        s.setActive(active);
        return s;
    }

    private static ProductRequest request(String code, long categoryId, Long supplierId) {
        return new ProductRequest(code, "Vòi sen", categoryId, supplierId, "bộ",
                new BigDecimal("500000"), new BigDecimal("350000"), BigDecimal.ONE, null, null, null);
    }

    @Test
    void cannotHideCategoryThatStillHasProducts() {
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(category(1, "Gạch", true)));
        when(productRepo.countByCategoryIdAndActiveTrue(1L)).thenReturn(6L);

        assertThatThrownBy(() -> service.deactivateCategory(1L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("còn 6 sản phẩm");
    }

    @Test
    void editingProductKeepsItsInactiveSupplier() {
        Category cat = category(1, "Thiết bị vệ sinh", true);
        Supplier oldSupplier = supplier(9, "NPP cũ", false);   // đã ngừng hợp tác
        Product p = new Product();
        p.setId(5L);
        p.setCategory(cat);
        p.setSupplier(oldSupplier);
        when(productRepo.findAllByIdForUpdate(List.of(5L))).thenReturn(List.of(p));   // sửa sản phẩm phải đọc kèm khoá dòng
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(cat));
        when(supplierRepo.findById(9L)).thenReturn(Optional.of(oldSupplier));

        // Sửa giá nhưng giữ nguyên NPP cũ -> vẫn lưu được, NPP không bị mất.
        var res = service.updateProduct(5L, request(null, 1L, 9L));
        assertThat(res.supplierId()).isEqualTo(9L);
        assertThat(res.supplierActive()).isFalse();
    }

    @Test
    void cannotPickAnotherInactiveSupplier() {
        Category cat = category(1, "Thiết bị vệ sinh", true);
        Product p = new Product();
        p.setId(5L);
        p.setCategory(cat);
        when(productRepo.findAllByIdForUpdate(List.of(5L))).thenReturn(List.of(p));   // sửa sản phẩm phải đọc kèm khoá dòng
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(cat));
        when(supplierRepo.findById(9L)).thenReturn(Optional.of(supplier(9, "NPP cũ", false)));

        assertThatThrownBy(() -> service.updateProduct(5L, request(null, 1L, 9L)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("ngừng hợp tác");
    }

    @Test
    void duplicateProductCodeIsRejectedWithClearMessage() {
        Product other = new Product();
        other.setId(2L);
        other.setName("Ống PPR D20");
        when(productRepo.findFirstByCode("SP001")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.createProduct(request("SP001", 1L, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Ống PPR D20");
    }

    @Test
    void restoringProductRequiresActiveCategory() {
        Product p = new Product();
        p.setId(5L);
        p.setActive(false);
        p.setCategory(category(1, "Gạch", false));
        when(productRepo.findAllByIdForUpdate(List.of(5L))).thenReturn(List.of(p));   // sửa sản phẩm phải đọc kèm khoá dòng

        assertThatThrownBy(() -> service.restoreProduct(5L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Khôi phục nhóm hàng trước");
    }

    /**
     * GHI ĐÈ GIÁ NHẬP MỚI (lỗi số 5 trong design/NHAT_KY_SUA_LOI.md).
     * Chủ mở form sửa lúc giá nhập 350.000. Sau đó có phiếu nhập đổi giá nhập thành 380.000. Chủ chỉ sửa giá bán rồi lưu:
     * form gửi kèm giá nhập cũ 350.000 -> trước đây ghi đè mất 380.000, giờ phải bị từ chối.
     */
    @Test
    void editingFromStaleFormDoesNotOverwriteNewCostPrice() {
        Product p = new Product();
        p.setId(5L);
        p.setCategory(category(1, "Thiết bị vệ sinh", true));
        p.setSalePrice(new BigDecimal("500000"));
        p.setCostPrice(new BigDecimal("380000"));   // giá mới do phiếu nhập vừa ghi
        when(productRepo.findAllByIdForUpdate(List.of(5L))).thenReturn(List.of(p));

        // Hai tham số cuối: giá bán và giá nhập mà form ĐANG HIỆN lúc mở (500.000 và 350.000).
        ProductRequest fromOldForm = new ProductRequest(null, "Vòi sen", 1L, null, "bộ",
                new BigDecimal("550000"), new BigDecimal("350000"), BigDecimal.ONE, null,
                new BigDecimal("500000"), new BigDecimal("350000"));
        assertThatThrownBy(() -> service.updateProduct(5L, fromOldForm))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Giá nhập")
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("CONCURRENT_UPDATE");
        assertThat(p.getCostPrice()).isEqualByComparingTo("380000");
        assertThat(p.getSalePrice()).isEqualByComparingTo("500000");
    }
}
