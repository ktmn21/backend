package com.naryndrive.security;

// RateLimitFilter.java — correct imports

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter implements Filter {

    @Value("${app.rate-limit.task-create-per-minute:5}")
    private int requestsPerMinute;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) req;
        HttpServletResponse httpRes = (HttpServletResponse) res;

        if ("POST".equalsIgnoreCase(httpReq.getMethod())
                && httpReq.getRequestURI().endsWith("/tasks")) {

            String ip = httpReq.getRemoteAddr();
            Bucket bucket = buckets.computeIfAbsent(ip, k ->
                    Bucket.builder()
                          .addLimit(Bandwidth.builder()
                              .capacity(requestsPerMinute)
                              .refillGreedy(requestsPerMinute, Duration.ofMinutes(1))
                              .build())
                          .build());

            if (!bucket.tryConsume(1)) {
                httpRes.setStatus(429);
                httpRes.setContentType("application/json");
                httpRes.getWriter().write(
                    "{\"success\":false,\"message\":\"Too many requests. Please slow down.\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
