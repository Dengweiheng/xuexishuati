package com.example.studyquiz.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 页面访问拦截：未登录时重定向到登录页，并带上原始访问地址。
 */
@Component
public class PageAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        Object sessionUser = session == null ? null : session.getAttribute(AuthInterceptor.SESSION_USER_KEY);
        if (sessionUser instanceof LoginUser loginUser) {
            request.setAttribute(AuthInterceptor.REQUEST_USER_KEY, loginUser);
            return true;
        }
        String target = request.getRequestURI();
        String query = request.getQueryString();
        if (query != null && !query.isBlank()) {
            target += "?" + query;
        }
        String redirect = URLEncoder.encode(target, StandardCharsets.UTF_8);
        response.sendRedirect(request.getContextPath() + "/login?redirect=" + redirect);
        return false;
    }
}
