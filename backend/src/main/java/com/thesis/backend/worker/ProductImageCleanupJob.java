package com.thesis.backend.worker;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.service.storage.MinioService;
import com.thesis.backend.shared.enums.EStorageFolder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * DỌN ẢNH THỪA, tự chạy lúc 3 giờ sáng mỗi ngày.
 *
 * Ảnh thừa từ đâu ra: người dùng chọn ảnh (ảnh lên kho ngay) rồi bấm Huỷ, hoặc thay ảnh mới. Chỉ xoá ảnh đã quá 24 giờ mà
 * không sản phẩm nào dùng, để không xoá nhầm ảnh của người đang nhập dở.
 *
 * Cú pháp: cron = "giây phút giờ ngày tháng thứ", nên "0 0 3 * * *" là 3 giờ 00 phút 00 giây mỗi ngày.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductImageCleanupJob {
    private static final Duration MIN_AGE = Duration.ofHours(24);

    private final MinioService _minioService;
    private final ProductRepository _productRepository;

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Ho_Chi_Minh")
    public void run() {
        AtomicInteger deleted = new AtomicInteger();

        _minioService.forEachBatch(EStorageFolder.PRODUCT, Instant.now().minus(MIN_AGE), paths -> {
            Set<String> used = _productRepository.findUsedImageUrls(paths);
            List<String> unused = paths.stream().filter(path -> !used.contains(path)).toList();
            _minioService.delete(unused);
            deleted.addAndGet(unused.size());
        });

        log.info("Đã xóa {} ảnh sản phẩm không được sử dụng", deleted.get());
    }
}
