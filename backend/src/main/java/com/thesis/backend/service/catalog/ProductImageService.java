package com.thesis.backend.service.catalog;

import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.entity.catalog.ProductImage;
import com.thesis.backend.repository.catalog.ProductImageRepository;
import com.thesis.backend.repository.catalog.ProductRepository;
import com.thesis.backend.shared.exception.ApiException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NGHIỆP VỤ ẢNH SẢN PHẨM (thêm 21/12/2026 – góp ý của chủ cửa hàng sau buổi demo, design/decisions.md D24).
 *
 * Mục đích: trên màn hình bán hàng, cho khách xem kiểu dáng sản phẩm trước khi vào kho lấy hàng.
 * Quy tắc:
 *   - Ảnh KHÔNG bắt buộc; mỗi sản phẩm tối đa 1 ảnh (lưu ảnh mới = thay ảnh cũ).
 *   - Chỉ nhận JPG, PNG, WEBP, tối đa 1 MB. Loại ảnh được xác định bằng NỘI DUNG file (mấy byte đầu),
 *     không tin tên file hay Content-Type do trình duyệt gửi – tránh việc đổi đuôi một file độc hại thành ".jpg".
 *   - Ai được làm gì: xem ảnh – CHỦ và NHÂN VIÊN; thêm / đổi / xoá ảnh – CHỦ
 *     (SecurityConfig: POST/DELETE "/api/products/**" chỉ dành cho OWNER – không phải sửa SecurityConfig).
 *
 * Ví dụ luồng: CHỦ chọn ảnh "voi-sen.jpg" 4 MB trên điện thoại -> trình duyệt thu nhỏ còn ~200 KB (JPEG)
 *   -> POST /api/products/12/image -> saveImage(12, bytes) -> lưu bảng product_image -> trả "phiên bản ảnh" mới.
 */
@Service
@RequiredArgsConstructor
public class ProductImageService {

    /** Dung lượng tối đa của một ảnh: 1 MB = 1.048.576 byte (khớp CHECK ck_product_image_size trong V0005). */
    public static final int MAX_BYTES = 1_048_576;

    /** Câu báo lỗi (tiếng Việt) – để public cho unit test so sánh. */
    public static final String MSG_EMPTY = "Chưa chọn ảnh hoặc file ảnh rỗng.";
    public static final String MSG_TOO_LARGE = "Ảnh quá lớn (tối đa 1 MB). Hãy chọn ảnh khác hoặc chụp lại với độ phân giải thấp hơn.";
    public static final String MSG_INVALID = "Chỉ nhận ảnh JPG, PNG hoặc WEBP.";

    // "final" + @RequiredArgsConstructor (Lombok): Spring tự truyền 2 repository này vào khi tạo service.
    private final ProductImageRepository _imageRepository;
    private final ProductRepository _productRepository;

    /**
     * Lưu (thêm mới hoặc thay) ảnh của một sản phẩm.
     *
     * Ví dụ: saveImage(12, <các byte của ảnh JPEG 200 KB>) -> 1797865525459 (phiên bản ảnh mới)
     *
     * Các bước:
     *   1. Sản phẩm phải tồn tại (kể cả đang "ngừng kinh doanh" – vẫn cho đổi ảnh).
     *   2. Kiểm tra file: không rỗng, <= 1 MB, đúng là JPG / PNG / WEBP.
     *   3. Có ảnh cũ thì ghi đè, chưa có thì tạo dòng mới; ghi thời điểm lưu.
     *
     * @param productId mã sản phẩm
     * @param data      các byte của file ảnh (đã được trình duyệt thu nhỏ)
     * @return phiên bản ảnh mới (số mili-giây của thời điểm lưu) – giao diện gắn vào đường dẫn ảnh (?v=...)
     * @throws ApiException 404 NOT_FOUND (không có sản phẩm); 400 IMAGE_EMPTY / IMAGE_INVALID; 413 IMAGE_TOO_LARGE
     */
    @Transactional
    public long saveImage(Long productId, byte[] data) {
        // Bước 1: sản phẩm phải tồn tại.
        if (!_productRepository.existsById(productId)) {
            throw ApiException.notFound("Sản phẩm", productId);
        }

        // Bước 2: kiểm tra file (thứ tự: rỗng -> quá lớn -> sai loại).
        if (data == null || data.length == 0) {
            throw ApiException.badRequest("IMAGE_EMPTY", MSG_EMPTY);
        }
        if (data.length > MAX_BYTES) {
            // 413 Content Too Large: mã HTTP chuẩn cho "dữ liệu gửi lên quá lớn".
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "IMAGE_TOO_LARGE", MSG_TOO_LARGE);
        }
        String contentType = detectContentType(data);
        if (contentType == null) {
            throw ApiException.badRequest("IMAGE_INVALID", MSG_INVALID);
        }

        // Bước 3: tìm ảnh cũ (nếu có) để ghi đè; không có thì tạo đối tượng mới.
        // orElseGet(...): chỉ tạo đối tượng mới khi Optional rỗng.
        ProductImage image = _imageRepository.findById(productId).orElseGet(() -> {
            ProductImage fresh = new ProductImage();
            fresh.setProductId(productId);
            return fresh;
        });
        image.setContentType(contentType);
        image.setSizeBytes(data.length);
        image.setData(data);
        // Cắt về đơn vị mili-giây vì cột DATETIME(3) chỉ giữ 3 chữ số lẻ của giây: nếu để nguyên nano-giây,
        // MySQL sẽ làm tròn và "phiên bản ảnh" trả về lúc này sẽ lệch với giá trị đọc lại từ CSDL sau đó.
        image.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        _imageRepository.save(image);
        return toVersion(image.getUpdatedAt());
    }

    /**
     * Lấy ảnh của một sản phẩm để trả cho trình duyệt.
     *
     * @param productId mã sản phẩm
     * @return entity ảnh (có đủ các byte + loại ảnh)
     * @throws ApiException 404 NOT_FOUND nếu sản phẩm chưa có ảnh
     */
    @Transactional(readOnly = true)
    public ProductImage getImage(Long productId) {
        return _imageRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Ảnh của sản phẩm", productId));
    }

    /**
     * Xoá ảnh của một sản phẩm. Gọi khi sản phẩm không có ảnh cũng không lỗi (kết quả vẫn là "không có ảnh").
     *
     * @param productId mã sản phẩm
     */
    @Transactional
    public void deleteImage(Long productId) {
        if (_imageRepository.existsById(productId)) {
            _imageRepository.deleteById(productId);
        }
    }

    /**
     * Gắn "phiên bản ảnh" vào danh sách sản phẩm trả cho giao diện (null = sản phẩm chưa có ảnh).
     *
     * Ví dụ: [SP1, SP2, SP3], chỉ SP2 có ảnh lưu lúc 1797865525459
     *   -> [SP1 (imageVersion=null), SP2 (imageVersion=1797865525459), SP3 (imageVersion=null)]
     *
     * Chỉ tốn MỘT câu SQL nhẹ cho cả danh sách (xem ProductImageRepository.findVersions).
     *
     * @param products danh sách sản phẩm (record ProductResponse – không sửa được nên tạo bản sao có imageVersion)
     * @return danh sách mới, cùng thứ tự
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> attachVersions(List<ProductResponse> products) {
        if (products.isEmpty()) {
            return products;   // danh sách rỗng: không gọi CSDL (câu "IN ()" rỗng là SQL không hợp lệ)
        }
        // Bước 1: lấy danh sách mã sản phẩm.
        List<Long> ids = products.stream().map(ProductResponse::id).toList();
        // Bước 2: hỏi CSDL những sản phẩm nào có ảnh -> Map "mã sản phẩm -> phiên bản ảnh".
        // Collectors.toMap(khoá, giá trị): gom danh sách thành Map.
        Map<Long, Long> versions = _imageRepository.findVersions(ids).stream()
                .collect(Collectors.toMap(ProductImageRepository.ImageVersion::getProductId,
                        v -> toVersion(v.getUpdatedAt())));
        // Bước 3: tạo bản sao từng sản phẩm kèm phiên bản ảnh (map.get trả null nếu không có ảnh).
        return products.stream().map(p -> p.withImageVersion(versions.get(p.id()))).toList();
    }

    /** Như attachVersions nhưng cho MỘT sản phẩm (dùng cho GET /api/products/{id}). */
    @Transactional(readOnly = true)
    public ProductResponse attachVersion(ProductResponse product) {
        return attachVersions(List.of(product)).get(0);
    }

    /**
     * Nhận biết loại ảnh bằng "chữ ký" ở đầu file (magic bytes) – không dựa vào tên hay đuôi file.
     *
     * Ví dụ: FF D8 FF ...                          -> "image/jpeg"
     *        89 50 4E 47 0D 0A 1A 0A ...           -> "image/png"
     *        "RIFF" + 4 byte bất kỳ + "WEBP" ...   -> "image/webp"
     *        "<svg ..." hoặc file .exe đổi tên     -> null (không nhận)
     *
     * @param data các byte của file
     * @return loại ảnh, hoặc null nếu không phải 3 loại trên
     */
    static String detectContentType(byte[] data) {
        if (data == null) {
            return null;
        }
        // JPEG: 3 byte đầu FF D8 FF. "(byte) 0xFF": số 255 viết dạng hex, ép về kiểu byte (Java so sánh theo kiểu byte).
        if (data.length >= 3 && data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 && data[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        // PNG: 8 byte đầu cố định 89 50 4E 47 0D 0A 1A 0A.
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        if (startsWith(data, 0, png)) {
            return "image/png";
        }
        // WEBP: "RIFF" (byte 0–3), độ dài file (byte 4–7, bỏ qua), "WEBP" (byte 8–11).
        if (startsWith(data, 0, new byte[] {'R', 'I', 'F', 'F'}) && startsWith(data, 8, new byte[] {'W', 'E', 'B', 'P'})) {
            return "image/webp";
        }
        return null;
    }

    /** data có chứa đúng dãy "prefix" bắt đầu từ vị trí "offset" không. */
    private static boolean startsWith(byte[] data, int offset, byte[] prefix) {
        if (data.length < offset + prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[offset + i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Đổi thời điểm lưu ảnh thành "phiên bản ảnh" (số mili-giây tính từ 1/1/1970).
     * ZoneId.systemDefault(): múi giờ của máy chạy ứng dụng (BackendApplication đã đặt Asia/Ho_Chi_Minh).
     */
    static long toVersion(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
