package com.thesis.backend.service.catalog;

import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.entity.catalog.ProductImage;
import com.thesis.backend.entity.catalog.StockStatus;
import com.thesis.backend.repository.catalog.ProductImageRepository;
import com.thesis.backend.repository.catalog.ProductRepository;
import com.thesis.backend.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST: ảnh sản phẩm (21/12/2026 – D24). Không cần CSDL: 2 repository là mock (đối tượng giả của thư viện Mockito).
 *
 * Kiểm tra: nhận đúng 3 loại ảnh bằng chữ ký file; chặn file rỗng / quá 1 MB / không phải ảnh / sản phẩm không tồn tại;
 * lưu đúng thông tin; gắn "phiên bản ảnh" đúng sản phẩm.
 */
class ProductImageServiceTest {

    // mock(X.class): đối tượng giả – mọi hàm trả giá trị rỗng / false / null trừ khi dặn trước bằng when(...).thenReturn(...).
    private final ProductImageRepository imageRepo = mock(ProductImageRepository.class);
    private final ProductRepository productRepo = mock(ProductRepository.class);
    private final ProductImageService service = new ProductImageService(imageRepo, productRepo);

    /** Vài byte đầu của 3 loại ảnh hợp lệ (phần sau không quan trọng với việc nhận dạng). */
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    /** Tạo nhanh một sản phẩm trả về (imageVersion = null như CatalogService trả ra). */
    private static ProductResponse product(long id) {
        return new ProductResponse(id, "SP" + id, "Sản phẩm " + id, 1L, "Nhóm", null, null, "cái",
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, StockStatus.IN_STOCK,
                true, true, null, null);
    }

    @Test
    void detectsImageTypeBySignatureNotByName() {
        assertThat(ProductImageService.detectContentType(JPEG)).isEqualTo("image/jpeg");
        assertThat(ProductImageService.detectContentType(PNG)).isEqualTo("image/png");
        assertThat(ProductImageService.detectContentType(WEBP)).isEqualTo("image/webp");
        // SVG (có thể chứa JavaScript), chữ thường, file quá ngắn, null -> không nhận
        assertThat(ProductImageService.detectContentType("<svg xmlns=".getBytes())).isNull();
        assertThat(ProductImageService.detectContentType("hello world".getBytes())).isNull();
        assertThat(ProductImageService.detectContentType(new byte[] {(byte) 0xFF, (byte) 0xD8})).isNull();
        assertThat(ProductImageService.detectContentType(null)).isNull();
    }

    @Test
    void rejectsMissingProductEmptyTooLargeAndNonImage() {
        // Sản phẩm 99 không tồn tại -> 404
        when(productRepo.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> service.saveImage(99L, JPEG))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));

        when(productRepo.existsById(1L)).thenReturn(true);
        // File rỗng
        assertThatThrownBy(() -> service.saveImage(1L, new byte[0]))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("IMAGE_EMPTY"));
        // Lớn hơn 1 MB đúng 1 byte -> 413
        byte[] big = new byte[ProductImageService.MAX_BYTES + 1];
        System.arraycopy(JPEG, 0, big, 0, JPEG.length);
        assertThatThrownBy(() -> service.saveImage(1L, big))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("IMAGE_TOO_LARGE");
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
                });
        // Không phải ảnh (file SVG)
        assertThatThrownBy(() -> service.saveImage(1L, "<svg onload=alert(1)>".getBytes()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("IMAGE_INVALID"));
        // Không lần nào được lưu vào CSDL
        verify(imageRepo, never()).save(any());
    }

    @Test
    void savesNewImageWithDetectedTypeSizeAndVersion() {
        when(productRepo.existsById(5L)).thenReturn(true);
        when(imageRepo.findById(5L)).thenReturn(Optional.empty());

        long version = service.saveImage(5L, PNG);

        // ArgumentCaptor: "bắt" đối tượng đã truyền vào imageRepo.save(...) để kiểm tra từng trường.
        ArgumentCaptor<ProductImage> saved = ArgumentCaptor.forClass(ProductImage.class);
        verify(imageRepo).save(saved.capture());
        ProductImage img = saved.getValue();
        assertThat(img.getProductId()).isEqualTo(5L);
        assertThat(img.getContentType()).isEqualTo("image/png");   // theo chữ ký file, không theo tên file
        assertThat(img.getSizeBytes()).isEqualTo(PNG.length);
        assertThat(img.getData()).isEqualTo(PNG);
        assertThat(img.getUpdatedAt().getNano() % 1_000_000).isZero();   // đã cắt về mili-giây (khớp DATETIME(3))
        assertThat(version).isEqualTo(ProductImageService.toVersion(img.getUpdatedAt()));
    }

    @Test
    void attachesVersionOnlyToProductsThatHaveImage() {
        LocalDateTime savedAt = LocalDateTime.of(2026, 12, 21, 10, 30, 0, 123_000_000);
        // Giả lập kết quả truy vấn: chỉ sản phẩm 2 có ảnh.
        ProductImageRepository.ImageVersion v2 = mock(ProductImageRepository.ImageVersion.class);
        when(v2.getProductId()).thenReturn(2L);
        when(v2.getUpdatedAt()).thenReturn(savedAt);
        when(imageRepo.findVersions(anyCollection())).thenReturn(List.of(v2));

        List<ProductResponse> result = service.attachVersions(List.of(product(1), product(2), product(3)));

        assertThat(result).extracting(ProductResponse::id).containsExactly(1L, 2L, 3L);   // giữ nguyên thứ tự
        assertThat(result.get(0).imageVersion()).isNull();
        assertThat(result.get(1).imageVersion()).isEqualTo(ProductImageService.toVersion(savedAt));
        assertThat(result.get(2).imageVersion()).isNull();
    }

    @Test
    void emptyListDoesNotQueryDatabase() {
        assertThat(service.attachVersions(List.of())).isEmpty();
        verify(imageRepo, never()).findVersions(anyCollection());
    }
}
