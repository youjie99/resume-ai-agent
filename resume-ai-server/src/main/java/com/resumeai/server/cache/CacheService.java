package com.resumeai.server.cache;

import java.time.Duration;

public interface CacheService {
    void put(String key, String value);
    void put(String key, String value, Duration ttl);
    String get(String key);
}
