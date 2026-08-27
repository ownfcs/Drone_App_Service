package com.agrispray.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

// Guards /api/v1/admin/** with a shared-secret header so the transactions
// dashboard isn't wide open to anyone who finds the URL. Not full auth, but
// enough for a small internal tool; swap for real auth if this grows.
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final String adminToken;

    public AdminAuthInterceptor(@Value("${admin.dashboard.token}") String adminToken) {
        this.adminToken = adminToken;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String provided = request.getHeader("X-Admin-Token");
        if (provided == null || !provided.equals(adminToken)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or missing admin token");
            return false;
        }
        return true;
    }
}
