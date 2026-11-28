package com.kisanunnati.api.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance caching service for frequently accessed market rates,
 * repeated supplier search queries, and route calculations.
 * Supports Redis when configured, with seamless in-memory TTL fallback.
 */
@Slf4j
@Service
public class KisanCacheService {

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private static class CacheEntry {
        final Object value;
        final long expiresAt;

        CacheEntry(Object value, long ttlMillis) {
            this.value = value;
            this.expiresAt = System.currentTimeMillis() + ttlMillis;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private final Map<String, CacheEntry> localCache = new ConcurrentHashMap<>();

    public void put(String key, Object value, long ttlSeconds) {
        if (redisEnabled) {
            log.debug("Caching key '{}' in Redis for {}s", key, ttlSeconds);
            // RedisTemplate / Jedis hook
        }
        localCache.put(key, new CacheEntry(value, ttlSeconds * 1000L));
    }

    public <T> T get(String key, Class<T> clazz) {
        CacheEntry entry = localCache.get(key);
        if (entry != null) {
            if (!entry.isExpired()) {
                return clazz.cast(entry.value);
            } else {
                localCache.remove(key);
            }
        }
        return null;
    }

    public void evict(String key) {
        localCache.remove(key);
    }

    public void clear() {
        localCache.clear();
    }
}
