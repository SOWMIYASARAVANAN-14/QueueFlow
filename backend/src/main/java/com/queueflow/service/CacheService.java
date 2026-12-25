package com.queueflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

/**
 * Lightweight Redis JSON cache helper that fails open gracefully when Redis
 * is disabled or temporarily unavailable so core database operations never break.
 */
@Service
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final boolean enabled;

    public CacheService(
        ObjectProvider<StringRedisTemplate> redisProvider,
        ObjectMapper mapper,
        @Value("${app.redis.enabled:true}") boolean enabled
    ) {
        this.redis = redisProvider.getIfAvailable();
        this.mapper = mapper;
        this.enabled = enabled;
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        if (!enabled || redis == null) return Optional.empty();
        try {
            String raw = redis.opsForValue().get(key);
            if (raw == null || raw.isBlank()) return Optional.empty();
            return Optional.of(mapper.readValue(raw, type));
        } catch (Exception ex) {
            log.debug("Cache GET skipped for {}: {}", key, ex.getMessage());
            return Optional.empty();
        }
    }

    public void set(String key, Object value, Duration ttl) {
        if (!enabled || redis == null || value == null) return;
        try {
            String json = mapper.writeValueAsString(value);
            redis.opsForValue().set(key, json, ttl);
        } catch (Exception ex) {
            log.debug("Cache SET skipped for {}: {}", key, ex.getMessage());
        }
    }

    public void delete(String key) {
        if (!enabled || redis == null) return;
        try {
            redis.delete(key);
        } catch (Exception ex) {
            log.debug("Cache DELETE skipped for {}: {}", key, ex.getMessage());
        }
    }

    public void deleteByPattern(String pattern) {
        if (!enabled || redis == null) return;
        try {
            Set<String> keys = redis.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception ex) {
            log.debug("Cache pattern DELETE skipped for {}: {}", pattern, ex.getMessage());
        }
    }
}
