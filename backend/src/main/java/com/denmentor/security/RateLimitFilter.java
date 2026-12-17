package com.denmentor.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    private static class WindowCounter {
        long windowStartEpochSec = Instant.now().getEpochSecond();
        AtomicInteger count = new AtomicInteger(0);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/v1/auth/") || uri.startsWith("/api/v1/public/contact")) {
            String key = request.getRemoteAddr() + ":" + uri;
            long now = Instant.now().getEpochSecond();
            WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter());
            synchronized (counter) {
                if (now - counter.windowStartEpochSec >= 60) {
                    counter.windowStartEpochSec = now;
                    counter.count.set(0);
                }
                if (counter.count.incrementAndGet() > MAX_REQUESTS_PER_MINUTE) {
                    response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"success\":false,\"status\":429,\"message\":\"Too many requests. Please try again in a minute.\"}");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}

