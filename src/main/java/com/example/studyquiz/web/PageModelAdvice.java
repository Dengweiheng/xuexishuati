package com.example.studyquiz.web;

import com.example.studyquiz.auth.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 向所有页面模板注入当前登录用户，供导航菜单和按钮权限判断使用。
 */
@ControllerAdvice(basePackages = "com.example.studyquiz.web")
public class PageModelAdvice {

    @ModelAttribute
    public void addLoginUser(HttpServletRequest request, Model model) {
        Object user = request.getAttribute(AuthInterceptor.REQUEST_USER_KEY);
        if (user != null) {
            model.addAttribute("loginUser", user);
        }
    }
}
