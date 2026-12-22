package com.thesis.backend.service.cache;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.thesis.backend.shared.constant.CacheKey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {
    private final ObjectMapper _objectMapper;

    public record CacheEntry(
            String payload, // value dạng json
            Class<?> valueClass, // tên class (để log, debug)
            Instant createdAt, // thời điểm lưu
            Instant expiresAt, // thời điểm hết hạn
            long ttlNanos // thời gian sống - nano giây
    ) {
    }

    private final Cache<String, CacheEntry> _cache = Caffeine.newBuilder()
            .maximumSize(100_000)
            .expireAfter(new Expiry<String, CacheEntry>() {
                @Override
                public long expireAfterCreate(String key, CacheEntry entry, long currentTime) {
                    return entry.ttlNanos();
                }

                @Override
                public long expireAfterUpdate(String key, CacheEntry entry, long currentTime, long currentDuration) {
                    return entry.ttlNanos();
                }

                @Override
                public long expireAfterRead(String key, CacheEntry entry, long currentTime, long currentDuration) {
                    return currentDuration; // Không gia hạn thêm khi chỉ đọc
                }
            })
            .build();

    public <T> void set(String key, T value, Duration expiration) {
        if (key == null || key.isBlank() || value == null)
            return;
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            expiration = CacheKey.DEFAULT_EXPIRATION;
        }
        try {
            String json = _objectMapper.writeValueAsString(value);
            Instant now = Instant.now();
            CacheEntry entry = new CacheEntry(
                    json,
                    value.getClass(),
                    now,
                    now.plus(expiration),
                    expiration.toNanos());
            _cache.put(key, entry);
        } catch (Exception e) {
            log.error("Failed to set cache | Key: {} | ValueType: {} | Expiration: {}",
                    key, value.getClass().getSimpleName(), expiration, e);
        }
    }

    public boolean delete(String key) {
        if (key == null || key.isBlank())
            return false;
        return _cache.asMap().remove(key) != null;
    }

    public <T> void deleteByValue(String keyPrefix, T value) {
        if (keyPrefix == null || keyPrefix.isBlank() || value == null)
            return;
        String json = _objectMapper.writeValueAsString(value);
        _cache.asMap().entrySet().removeIf(
                item -> item.getKey().startsWith(keyPrefix) && json.equals(item.getValue().payload()));
    }

    public void clear() {
        _cache.invalidateAll();
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        if (key == null || key.isBlank())
            return null;
        try {
            CacheEntry entry = _cache.getIfPresent(key);
            if (entry == null || entry.payload() == null) {
                return null;
            }
            if (Instant.now().isAfter(entry.expiresAt())) {
                _cache.invalidate(key);
                return null;
            }
            return (T) _objectMapper.readValue(entry.payload(), entry.valueClass());
        } catch (Exception e) {
            log.error("Failed to decode cache | Key: {}", key, e);
            return null;
        }
    }
}
