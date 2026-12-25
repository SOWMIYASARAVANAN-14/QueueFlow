package com.queueflow.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);
    private static final String PREFIX = "queueflow:jwt:blacklist:";

    private final StringRedisTemplate redis;
    private final boolean redisEnabled;
    private final Map<String, Instant> localFallback = new ConcurrentHashMap<>();

    public TokenBlacklistService(
        ObjectProvider<StringRedisTemplate> redisProvider,
        @Value("${app.redis.enabled:true}") boolean redisEnabled
    ) {
        this.redis = redisProvider.getIfAvailable();
        this.redisEnabled = redisEnabled;
    }

    public void blacklist(String token, Instant expiresAt) {
        if (token == null || token.isBlank() || expiresAt == null) return;
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) return;

        String hash = sha256(token);
        if (redisEnabled && redis != null) {
            try {
                redis.opsForValue().set(PREFIX + hash, "1", ttl);
                return;
            } catch (Exception ex) {
                log.debug("Redis unavailable for JWT blacklist, using local fallback: {}", ex.getMessage());
            }
        }
        localFallback.entrySet().removeIf(e -> e.getValue().isBefore(Instant.now()));
        localFallback.put(hash, expiresAt);
    }

    public boolean isBlacklisted(String token) {
        if (token == null || token.isBlank()) return false;
        String hash = sha256(token);
        if (redisEnabled && redis != null) {
            try {
                Boolean exists = redis.hasKey(PREFIX + hash);
                if (Boolean.TRUE.equals(exists)) return true;
            } catch (Exception ex) {
                log.debug("Redis unavailable checking JWT blacklist: {}", ex.getMessage());
            }
        }
        Instant exp = localFallback.get(hash);
        if (exp == null) return false;
        if (exp.isBefore(Instant.now())) {
            localFallback.remove(hash);
            return false;
        }
        return true;
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
