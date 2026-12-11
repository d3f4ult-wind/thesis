package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.catalog.request.CategoryRequest;
import com.thesis.backend.dto.catalog.request.ProductRequest;
import com.thesis.backend.dto.catalog.request.SupplierRequest;
import com.thesis.backend.dto.catalog.response.CategoryResponse;
import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.dto.catalog.response.SupplierResponse;
import com.thesis.backend.service.catalog.CatalogService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER DANH MỤC – nhóm hàng, nhà phân phối, sản phẩm.
 * Chỉ nhận yêu cầu và gọi CatalogService; không chứa nghiệp vụ.
 * Mô tả API cho frontend: design/frontendInstruction.md mục 4.3 – 4.5.
 *
 * Quy ước REST dùng trong dự án:
 *   GET    = đọc            POST   = thêm mới (trả 201 Created)
 *   PUT    = sửa toàn bộ    DELETE = "xoá" (ở đây là ẩn, trả 204 No Content)
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class CatalogController extends BaseController {

    private final CatalogService _catalogService;

    // ===== /api/categories – nhóm hàng =====

    /**
     * GET /api/categories – danh sách nhóm hàng đang dùng.
     * GET /api/categories?includeInactive=true – lấy cả nhóm đã ẩn (trường "active" = false) để khôi phục.
     */
    @GetMapping("/categories")
    public List<CategoryResponse> categories(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return _catalogService.listCategories(includeInactive);
    }

    /** POST /api/categories – thêm nhóm hàng. */
    @PostMapping("/categories")
    // @ResponseStatus(CREATED): trả mã 201 thay vì 200 mặc định (chuẩn REST cho "đã tạo mới").
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest req) {
        return _catalogService.saveCategory(null, req);
    }

    /** PUT /api/categories/{id} – sửa tên nhóm hàng. */
    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return _catalogService.saveCategory(id, req);
    }

    /** DELETE /api/categories/{id} – ẩn nhóm hàng (bị chặn nếu còn sản phẩm đang kinh doanh – CATEGORY_IN_USE). */
    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)   // 204: thành công, không có nội dung trả về
    public void deleteCategory(@PathVariable Long id) {
        _catalogService.deactivateCategory(id);
    }

    /** POST /api/categories/{id}/restore – khôi phục nhóm hàng đã ẩn. */
    @PostMapping("/categories/{id}/restore")
    public CategoryResponse restoreCategory(@PathVariable Long id) {
        return _catalogService.restoreCategory(id);
    }

    // ===== /api/suppliers – nhà phân phối =====

    /** GET /api/suppliers[?includeInactive=true] – nhà phân phối đang hợp tác (hoặc tất cả). */
    @GetMapping("/suppliers")
    public List<SupplierResponse> suppliers(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return _catalogService.listSuppliers(includeInactive);
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierResponse createSupplier(@Valid @RequestBody SupplierRequest req) {
        return _catalogService.saveSupplier(null, req);
    }

    @PutMapping("/suppliers/{id}")
    public SupplierResponse updateSupplier(@PathVariable Long id, @Valid @RequestBody SupplierRequest req) {
        return _catalogService.saveSupplier(id, req);
    }

    /**
     * DELETE /api/suppliers/{id} – ngừng hợp tác (ẩn). Sản phẩm đang gắn NPP này KHÔNG bị đổi.
     * Trả về {"productCount": 5} = số sản phẩm đang kinh doanh vẫn ghi NPP này (để giao diện thông báo).
     */
    @DeleteMapping("/suppliers/{id}")
    public Map<String, Long> deleteSupplier(@PathVariable Long id) {
        return Map.of("productCount", _catalogService.deactivateSupplier(id));
    }

    /** POST /api/suppliers/{id}/restore – hợp tác lại. */
    @PostMapping("/suppliers/{id}/restore")
    public SupplierResponse restoreSupplier(@PathVariable Long id) {
        return _catalogService.restoreSupplier(id);
    }

    // ===== /api/products – sản phẩm =====

    /**
     * GET /api/products?q=ống&categoryId=1 – tìm sản phẩm.
     *
     * @param q          @RequestParam(required = false): tham số trên URL, không bắt buộc
     * @param categoryId lọc theo nhóm, không bắt buộc
     * @param includeInactive true = lấy cả sản phẩm đã ngừng kinh doanh (trường "active" = false)
     */
    @GetMapping("/products")
    public List<ProductResponse> products(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) Long categoryId,
                                          @RequestParam(defaultValue = "false") boolean includeInactive) {
        return _catalogService.searchProducts(q, categoryId, includeInactive);
    }

    @GetMapping("/products/{id}")
    public ProductResponse product(@PathVariable Long id) {
        return _catalogService.getProduct(id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest req) {
        return _catalogService.createProduct(req);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return _catalogService.updateProduct(id, req);
    }

    /** DELETE /api/products/{id} – ngừng kinh doanh (ẩn). */
    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        _catalogService.deactivateProduct(id);
    }

    /** POST /api/products/{id}/restore – kinh doanh lại sản phẩm đã ngừng. */
    @PostMapping("/products/{id}/restore")
    public ProductResponse restoreProduct(@PathVariable Long id) {
        return _catalogService.restoreProduct(id);
    }
}
