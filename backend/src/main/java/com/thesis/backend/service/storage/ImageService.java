package com.thesis.backend.service.storage;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.EStorageFolder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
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

    public String uploadCrop(EStorageFolder folder, String subFolder, BufferedImage image, Rectangle area) {
        byte[] content = ImageServiceExtension.crop(image, area);
        return _minioService.upload(folder, subFolder, ".jpg", MediaType.IMAGE_JPEG_VALUE,
                new ByteArrayInputStream(content), content.length);
    }

    public static class ImageServiceExtension {
        private static final long MAX_PIXELS = 40_000_000L;

        public record ImageType(String extension, String contentType) {
        }

        private ImageServiceExtension() {
        }

        public static BufferedImage decode(MultipartFile file) {
            try (InputStream stream = file.getInputStream();
                    ImageInputStream input = ImageIO.createImageInputStream(stream)) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    return null;
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                        return null;
                    }
                    return reader.read(0);
                } finally {
                    reader.dispose();
                }
            } catch (IOException | RuntimeException e) {
                log.warn("Failed to decode image", e);
                return null;
            }
        }

        public static byte[] crop(BufferedImage image, Rectangle area) {
            BufferedImage result = new BufferedImage(area.width, area.height, BufferedImage.TYPE_INT_RGB);
            int[] pixels = image.getRGB(area.x, area.y, area.width, area.height, null, 0, area.width);
            result.setRGB(0, 0, area.width, area.height, pixels, 0, area.width);
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                ImageIO.write(result, "jpg", output);
                return output.toByteArray();
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
            }
        }

        public static byte[] readHeader(MultipartFile file) {
            try (InputStream stream = file.getInputStream()) {
                return stream.readNBytes(HEADER_SIZE);
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
            }
        }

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
