package com.thesis.backend.service.cache;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class CacheService {
    private final StringRedisTemplate _redisTemplate;
    private final ObjectMapper _objectMapper;

    public <T> void set(String key, T value, Duration expiration) {
        if (key == null || key.isBlank() || value == null) {
            return;
        }
        Duration ttl = expiration == null || !expiration.isPositive() ? CacheKey.DEFAULT_EXPIRATION : expiration;
        String json = _objectMapper.writeValueAsString(value);
        CacheServiceExtension.execute(() -> {
            _redisTemplate.opsForValue().set(key, json, ttl);
            return null;
        });
    }

    public <T> void setPersistent(String key, T value) {
        if (key == null || key.isBlank() || value == null) {
            return;
        }
        String json = _objectMapper.writeValueAsString(value);
        CacheServiceExtension.execute(() -> {
            _redisTemplate.opsForValue().set(key, json);
            return null;
        });
    }

    public <T> T get(String key, Class<T> valueClass) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String json = CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().get(key));
        return CacheServiceExtension.decode(_objectMapper, json, valueClass);
    }

    public boolean delete(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(CacheServiceExtension.execute(() -> _redisTemplate.delete(key)));
    }

    public <T> void deleteByValue(String keyPrefix, T value) {
        if (keyPrefix == null || keyPrefix.isBlank() || value == null) {
            return;
        }
        String json = _objectMapper.writeValueAsString(value);
        CacheServiceExtension.execute(() -> {
            CacheServiceExtension.deleteByJson(_redisTemplate, keyPrefix, json);
            return null;
        });
    }

    @Slf4j
    public static class CacheServiceExtension {
        private static final int BATCH_SIZE = 500;

        private CacheServiceExtension() {
        }

        public static <T> T execute(Supplier<T> action) {
            try {
                return action.get();
            } catch (DataAccessException e) {
                log.error("Failed to access redis", e);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, ErrorMessage.CACHE_ERROR);
            }
        }

        public static <T> T decode(ObjectMapper objectMapper, String json, Class<T> valueClass) {
            if (json == null) {
                return null;
            }
            try {
                return objectMapper.readValue(json, valueClass);
            } catch (JacksonException e) {
                log.error("Failed to decode cache | ValueType: {}", valueClass.getSimpleName());
                return null;
            }
        }

        public static void deleteByJson(StringRedisTemplate redisTemplate, String keyPrefix, String json) {
            ScanOptions options = ScanOptions.scanOptions()
                    .match(keyPrefix.replaceAll("([\\\\*?\\[\\]])", "\\\\$1") + "*")
                    .count(BATCH_SIZE)
                    .build();
            List<String> keys = new ArrayList<>();
            try (Cursor<String> cursor = redisTemplate.scan(options)) {
                cursor.forEachRemaining(keys::add);
            }
            for (int start = 0; start < keys.size(); start += BATCH_SIZE) {
                List<String> batch = keys.subList(start, Math.min(start + BATCH_SIZE, keys.size()));
                List<String> values = redisTemplate.opsForValue().multiGet(batch);
                List<String> matchedKeys = new ArrayList<>();
                for (int index = 0; index < batch.size(); index++) {
                    if (json.equals(values.get(index))) {
                        matchedKeys.add(batch.get(index));
                    }
                }
                if (!matchedKeys.isEmpty()) {
                    redisTemplate.delete(matchedKeys);
                }
            }
        }
    }
}
