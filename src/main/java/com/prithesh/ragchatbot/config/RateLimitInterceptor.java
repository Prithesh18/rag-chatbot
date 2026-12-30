package com.prithesh.ragchatbot.config;

import com.prithesh.ragchatbot.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple fixed-window limiter per client IP. Protects your LLM credits from being drained.
 * (Behind a reverse proxy, set server.forward-headers-strategy=framework so the real IP is seen.)
 */
public class RateLimitInterceptor implements HandlerInterceptor {

    private record Window(long startMillis, int count) {
    }

    private final int maxPerMinute;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitInterceptor(int maxPerMinute) {
        this.maxPerMinute = maxPerMinute;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true; // CORS preflight
        }
        long now = System.currentTimeMillis();
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis() > 60_000);
        }
        Window w = windows.compute(request.getRemoteAddr(), (ip, old) ->
                old == null || now - old.startMillis() > 60_000
                        ? new Window(now, 1)
                        : new Window(old.startMillis(), old.count() + 1));
        if (w.count() > maxPerMinute) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please slow down.");
        }
        return true;
    }
}
