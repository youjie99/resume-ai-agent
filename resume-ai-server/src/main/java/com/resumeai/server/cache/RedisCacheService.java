package com.resumeai.server.cache;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
@ConditionalOnProperty(name = "cache.type", havingValue = "redis")
public class RedisCacheService implements CacheService {
    private final StringRedisTemplate redis;
    public RedisCacheService(StringRedisTemplate redis) { this.redis = redis; }
    public void put(String key, String value) { redis.opsForValue().set(key, value); }
    public void put(String key, String value, Duration ttl) { redis.opsForValue().set(key, value, ttl); }
    public String get(String key) { return redis.opsForValue().get(key); }
}
