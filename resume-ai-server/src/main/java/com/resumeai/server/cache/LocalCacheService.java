package com.resumeai.server.cache;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.time.Duration;

@Service
@ConditionalOnProperty(name = "cache.type", havingValue = "local", matchIfMissing = true)
public class LocalCacheService implements CacheService {
    private final Map<String, Entry> values = new ConcurrentHashMap<>();
    public void put(String key, String value) { values.put(key, new Entry(value, Long.MAX_VALUE)); }
    public void put(String key, String value, Duration ttl) {
        values.put(key, new Entry(value, System.currentTimeMillis() + ttl.toMillis()));
    }
    public String get(String key) {
        Entry entry = values.get(key);
        if (entry == null) return null;
        if (entry.expiresAt < System.currentTimeMillis()) {
            values.remove(key);
            return null;
        }
        return entry.value;
    }
    private record Entry(String value, long expiresAt) {}
}
