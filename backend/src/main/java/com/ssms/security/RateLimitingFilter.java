package com.ssms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {
    private static class Bucket {
        long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);
        Bucket(long now) { this.windowStartMs = now; }
    }

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final int maxAuthRequestsPerMinute;

    public RateLimitingFilter(@Value("${app.rate-limit.auth-requests-per-minute:40}") int maxAuthRequestsPerMinute) {
        this.maxAuthRequestsPerMinute = maxAuthRequestsPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/auth/register")
                || path.startsWith("/api/v1/auth/forgot-password")) {
            String key = resolveClientIp(request) + ":" + path;
            long now = System.currentTimeMillis();
            Bucket b = buckets.compute(key, (k, existing) -> {
                if (existing == null || now - existing.windowStartMs > 60_000L) {
                    return new Bucket(now);
                }
                return existing;
            });
            if (b.count.incrementAndGet() > maxAuthRequestsPerMinute) {
                response.setStatus(429);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"success\":false,\"message\":\"Too many requests. Please wait a minute and try again.\",\"timestamp\":\""
                        + Instant.now() + "\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
