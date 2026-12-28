package com.thesis.backend.service.storage;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.EStorageFolder;

import lombok.RequiredArgsConstructor;

/**
 * NHẬN ẢNH NGƯỜI DÙNG TẢI LÊN: tối đa 5 MB, chỉ JPG, PNG, WEBP.
 *
 * Loại ảnh đoán bằng mấy byte đầu của file, không tin đuôi file hay loại do trình duyệt gửi lên. Đổi tên trang web chứa mã
 * độc thành "anh.png" thì vẫn bị phát hiện.
 */
@Service
@RequiredArgsConstructor
public class ImageService {
    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final int HEADER_SIZE = 12;

    private final MinioService _minioService;

    public String upload(EStorageFolder folder, String subFolder, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_EMPTY);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_SIZE);
        }

        ImageServiceExtension.ImageType type = ImageServiceExtension.detectType(ImageServiceExtension.readHeader(file));

        try (InputStream stream = file.getInputStream()) {
            return _minioService.upload(folder, subFolder, type.extension(), type.contentType(), stream,
                    file.getSize());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
        }
    }

    public static class ImageServiceExtension {
        public record ImageType(String extension, String contentType) {
        }

        private ImageServiceExtension() {
        }

        public static byte[] readHeader(MultipartFile file) {
            try (InputStream stream = file.getInputStream()) {
                return stream.readNBytes(HEADER_SIZE);
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
            }
        }

        /** File JPG luôn bắt đầu bằng ba byte FF D8 FF, PNG và WEBP cũng có dấu riêng. Không khớp dấu nào thì từ chối. */
        public static ImageType detectType(byte[] header) {
            if (hasBytes(header, 0, 0xFF, 0xD8, 0xFF)) {
                return new ImageType(".jpg", MediaType.IMAGE_JPEG_VALUE);
            }
            if (hasBytes(header, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
                return new ImageType(".png", MediaType.IMAGE_PNG_VALUE);
            }
            if (hasBytes(header, 0, 'R', 'I', 'F', 'F') && hasBytes(header, 8, 'W', 'E', 'B', 'P')) {
                return new ImageType(".webp", "image/webp");
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
        }

        public static boolean hasBytes(byte[] header, int offset, int... expected) {
            if (header.length < offset + expected.length) {
                return false;
            }
            for (int i = 0; i < expected.length; i++) {
                if ((header[offset + i] & 0xFF) != expected[i]) {
                    return false;
                }
            }
            return true;
        }
    }
}
