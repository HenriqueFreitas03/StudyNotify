package org.example.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Optional API-key protection for /api/**.
 * Enabled only when studynotify.security.api-key is non-blank.
 * Accepts header: X-API-Key (or Authorization: ApiKey <key>).
 */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    private final String apiKey;

    public ApiKeyFilter(@Value("${studynotify.security.api-key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (apiKey.isBlank()) return true; // disabled
        String path = request.getRequestURI();
        if (path == null) return true;
        if (!path.startsWith("/api/")) return true;
        // allow health/info and SSE stream handshake without breaking public probes? keep health open
        if (path.equals("/api/actuator") || path.startsWith("/api/actuator/")) return true;
        // allow preflight
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String provided = request.getHeader("X-API-Key");
        if (provided == null || provided.isBlank()) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.toLowerCase().startsWith("apikey ")) {
                provided = auth.substring(7).trim();
            }
        }
        if (apiKey.equals(provided)) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":\"error\",\"error\":\"Unauthorized: missing or invalid API key\"}");
    }
}
