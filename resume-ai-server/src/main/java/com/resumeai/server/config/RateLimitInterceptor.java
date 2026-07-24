package com.resumeai.server.config;

import com.resumeai.common.exception.BusinessException;
import com.resumeai.server.utils.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int generalLimit;
    private final int aiLimit;
    private final int authLimit;

    public RateLimitInterceptor(@Value("${rate-limit.general-per-minute:120}") int generalLimit,
                                @Value("${rate-limit.ai-per-minute:15}") int aiLimit,
                                @Value("${rate-limit.auth-per-minute:20}") int authLimit) {
        this.generalLimit = generalLimit;
        this.aiLimit = aiLimit;
        this.authLimit = authLimit;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        Long userId = UserContext.getUserId();
        String identity = userId == null ? request.getRemoteAddr() : userId.toString();
        boolean aiRequest = isAiRequest(request.getRequestURI(), request.getMethod());
        boolean authRequest = request.getRequestURI().startsWith("/auth/");
        int limit = authRequest ? authLimit : aiRequest ? aiLimit : generalLimit;
        String group = authRequest ? "auth" : aiRequest ? "ai" : "general";
        String key = identity + ":" + group;
        long minute = System.currentTimeMillis() / 60_000;
        Window window = windows.computeIfAbsent(key, ignored -> new Window(minute));
        synchronized (window) {
            if (window.minute != minute) {
                window.minute = minute;
                window.count = 0;
            }
            if (++window.count > limit) {
                throw new BusinessException("\u8bf7\u6c42\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
            }
        }
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> entry.getValue().minute < minute - 2);
        }
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - window.count)));
        return true;
    }

    private boolean isAiRequest(String path, String method) {
        if (!"POST".equalsIgnoreCase(method)) return false;
        return path.equals("/chat") || path.equals("/resume/upload") || path.equals("/resume/optimize")
                || path.startsWith("/job/") || path.startsWith("/interview/")
                || path.equals("/knowledge/ingest");
    }

    private static class Window {
        private long minute;
        private int count;
        private Window(long minute) { this.minute = minute; }
    }
}
