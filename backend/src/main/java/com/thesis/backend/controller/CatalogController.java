package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.catalog.request.CategoryRequest;
import com.thesis.backend.dto.catalog.request.ProductRequest;
import com.thesis.backend.dto.catalog.request.SupplierRequest;
import com.thesis.backend.dto.catalog.response.CategoryResponse;
import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.dto.catalog.response.SupplierResponse;
import com.thesis.backend.entity.catalog.ProductImage;
import com.thesis.backend.service.catalog.CatalogService;
import com.thesis.backend.service.catalog.ProductImageService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
    // (21/12/2026 – D24) ảnh sản phẩm: lưu / đọc / xoá ảnh và gắn "phiên bản ảnh" vào sản phẩm trả về.
    private final ProductImageService _productImageService;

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
        // (D24) Gắn "phiên bản ảnh" để giao diện biết sản phẩm nào có ảnh – thêm 1 câu SQL nhẹ cho cả danh sách.
        return _productImageService.attachVersions(_catalogService.searchProducts(q, categoryId, includeInactive));
    }

    @GetMapping("/products/{id}")
    public ProductResponse product(@PathVariable Long id) {
        return _productImageService.attachVersion(_catalogService.getProduct(id));
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest req) {
        return _catalogService.createProduct(req);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        // attachVersion: gắn lại phiên bản ảnh, nếu không phản hồi sẽ báo nhầm là sản phẩm chưa có ảnh (25/12/2026).
        return _productImageService.attachVersion(_catalogService.updateProduct(id, req));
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
        return _productImageService.attachVersion(_catalogService.restoreProduct(id));
    }

    // ===== /api/products/{id}/image – ảnh sản phẩm (21/12/2026 – góp ý của chủ cửa hàng, D24) =====

    /**
     * GET /api/products/{id}/image – trả về ảnh của sản phẩm (CHỦ và NHÂN VIÊN xem được).
     *
     * Ví dụ: GET /api/products/12/image?v=1797865525459 -> 200, Content-Type: image/jpeg, phần thân là các byte của ảnh.
     *        Sản phẩm chưa có ảnh -> 404 NOT_FOUND.
     *
     * Tham số "?v=..." (phiên bản ảnh) chỉ để đường dẫn ĐỔI mỗi khi ảnh đổi; server không đọc nó. Nhờ vậy cho phép
     * trình duyệt lưu tạm ảnh tới 1 năm (Cache-Control) mà vẫn không bao giờ hiện ảnh cũ.
     *
     * ResponseEntity<byte[]>: phản hồi HTTP tự dựng – tự đặt mã trạng thái, các header, phần thân là mảng byte.
     */
    @GetMapping("/products/{id}/image")
    public ResponseEntity<byte[]> productImage(@PathVariable Long id) {
        ProductImage image = _productImageService.getImage(id);
        return ResponseEntity.ok()
                // Loại nội dung lấy từ CSDL (đã kiểm tra bằng chữ ký file lúc lưu) – chỉ có thể là JPG / PNG / WEBP.
                .contentType(MediaType.parseMediaType(image.getContentType()))
                // "private": chỉ trình duyệt của người dùng được lưu tạm, máy chủ trung gian (proxy) không được lưu.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate())
                .body(image.getData());
    }

    /**
     * POST /api/products/{id}/image – thêm hoặc thay ảnh sản phẩm (chỉ CHỦ: SecurityConfig đã có POST /api/products/** -> OWNER).
     *
     * Gửi dạng multipart/form-data, trường tên "file" (giao diện js/products.js thu nhỏ ảnh trước khi gửi).
     * Ví dụ: curl -H "Authorization: Bearer <token>" -F "file=@voi-sen.jpg" http://localhost:8080/api/products/12/image
     *   -> 200 + sản phẩm có imageVersion mới. File không phải ảnh -> 400 IMAGE_INVALID; > 1 MB -> 413 IMAGE_TOO_LARGE.
     *
     * @param id   mã sản phẩm
     * @param file @RequestParam("file") MultipartFile: file người dùng gửi lên (Spring tự tách ra khỏi phần thân multipart)
     * @return sản phẩm sau khi lưu ảnh
     * @throws IOException hiếm gặp – lỗi đọc file tạm trên máy chủ (GlobalExceptionHandler ghi vào nhật ký lỗi)
     */
    @PostMapping(value = "/products/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse uploadProductImage(@PathVariable Long id, @RequestParam("file") MultipartFile file)
            throws IOException {
        _productImageService.saveImage(id, file.getBytes());
        return _productImageService.attachVersion(_catalogService.getProduct(id));
    }

    /** DELETE /api/products/{id}/image – xoá ảnh sản phẩm (chỉ CHỦ). Sản phẩm không có ảnh vẫn trả 204. */
    @DeleteMapping("/products/{id}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProductImage(@PathVariable Long id) {
        _productImageService.deleteImage(id);
    }
}
