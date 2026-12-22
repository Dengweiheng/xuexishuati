package com.example.studyquiz.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import com.example.studyquiz.auth.AuthInterceptor;
import com.example.studyquiz.auth.LoginUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Thymeleaf 页面路由。页面数据统一由前端脚本调用 /api/** 接口获取。
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String index(HttpServletRequest request) {
        return currentUser(request) == null ? "redirect:/login" : "redirect:/questions";
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request) {
        return currentUser(request) == null ? "login" : "redirect:/questions";
    }

    @GetMapping("/questions")
    public String questions() {
        return "questions";
    }

    @GetMapping("/tags")
    public String tags() {
        return "tags";
    }

    @GetMapping("/compose")
    public String compose() {
        return "compose";
    }

    @GetMapping("/practices")
    public String practices() {
        return "records";
    }

    @GetMapping("/practices/{id}")
    public String practice(@PathVariable Long id, Model model) {
        model.addAttribute("practiceId", id);
        return "practice";
    }

    @GetMapping("/wrong")
    public String wrong() {
        return "wrong";
    }

    @GetMapping("/stats")
    public String stats() {
        return "stats";
    }

    private LoginUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object user = session == null ? null : session.getAttribute(AuthInterceptor.SESSION_USER_KEY);
        return user instanceof LoginUser loginUser ? loginUser : null;
    }
}
