package com.thesis.backend.service.storage;

import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.EStorageFolder;

import io.minio.BucketExistsArgs;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectsArgs;
import io.minio.Result;
import io.minio.SetBucketPolicyArgs;
import io.minio.messages.DeleteError;
import io.minio.messages.DeleteObject;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {
    private static final int BATCH_SIZE = 1000;
    private static final String PUBLIC_READ_POLICY = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Principal": { "AWS": ["*"] },
                  "Action": ["s3:GetObject"],
                  "Resource": [%s]
                }
              ]
            }
            """;

    private final MinioClient _minioClient;

    @Value("${minio.bucket}")
    private String _bucket;

    @EventListener(ApplicationReadyEvent.class)
    public void initBucket() {
        try {
            if (!_minioClient.bucketExists(BucketExistsArgs.builder().bucket(_bucket).build())) {
                _minioClient.makeBucket(MakeBucketArgs.builder().bucket(_bucket).build());
            }
            _minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(_bucket)
                    .config(PUBLIC_READ_POLICY.formatted(MinioServiceExtension.getPublicResources(_bucket)))
                    .build());
        } catch (Exception e) {
            log.error("Không thể khởi tạo bucket MinIO: {}", _bucket, e);
        }
    }

    public String upload(EStorageFolder folder, String subFolder, String extension, String contentType,
            InputStream stream, long size) {
        String path = folder.getPath() + subFolder + "/" + UUID.randomUUID() + extension;

        try {
            _minioClient.putObject(PutObjectArgs.builder()
                    .bucket(_bucket)
                    .object(path)
                    .stream(stream, size, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw MinioServiceExtension.storageError("Không thể tải tệp lên MinIO", e);
        }

        return path;
    }

    public void delete(Collection<String> paths) {
        if (paths.isEmpty()) {
            return;
        }

        int failed = 0;
        try {
            Iterable<Result<DeleteError>> results = _minioClient.removeObjects(RemoveObjectsArgs.builder()
                    .bucket(_bucket)
                    .objects(paths.stream().map(DeleteObject::new).toList())
                    .build());
            for (Result<DeleteError> result : results) {
                DeleteError error = result.get();
                log.error("Không thể xóa tệp {}: {}", error.objectName(), error.message());
                failed++;
            }
        } catch (Exception e) {
            throw MinioServiceExtension.storageError("Không thể xóa tệp trên MinIO", e);
        }

        if (failed > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, ErrorMessage.STORAGE_ERROR);
        }
    }

    public void forEachBatch(EStorageFolder folder, Instant modifiedBefore, Consumer<List<String>> consumer) {
        Iterable<Result<Item>> results = _minioClient.listObjects(ListObjectsArgs.builder()
                .bucket(_bucket)
                .prefix(folder.getPath())
                .recursive(true)
                .build());

        List<String> batch = new ArrayList<>();
        for (Result<Item> result : results) {
            Item item = MinioServiceExtension.getItem(result);
            if (item.isDir() || !item.lastModified().toInstant().isBefore(modifiedBefore)) {
                continue;
            }
            batch.add(item.objectName());
            if (batch.size() == BATCH_SIZE) {
                consumer.accept(List.copyOf(batch));
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            consumer.accept(List.copyOf(batch));
        }
    }

    public static class MinioServiceExtension {
        private MinioServiceExtension() {
        }

        public static Item getItem(Result<Item> result) {
            try {
                return result.get();
            } catch (Exception e) {
                throw storageError("Không thể đọc danh sách tệp trên MinIO", e);
            }
        }

        public static String getPublicResources(String bucket) {
            return Arrays.stream(EStorageFolder.values())
                    .filter(EStorageFolder::isPublic)
                    .map(folder -> "\"arn:aws:s3:::" + bucket + "/" + folder.getPath() + "*\"")
                    .collect(Collectors.joining(", "));
        }

        public static ResponseStatusException storageError(String message, Exception e) {
            log.error(message, e);
            return new ResponseStatusException(HttpStatus.BAD_GATEWAY, ErrorMessage.STORAGE_ERROR);
        }
    }
}
