package com.example.studyquiz.controller;

import com.example.studyquiz.auth.AuthInterceptor;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.dto.LoginRequest;
import com.example.studyquiz.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginUser> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        LoginUser loginUser = authService.login(request);
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, loginUser);
        return Result.ok(loginUser);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<LoginUser> me(@RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser loginUser) {
        return Result.ok(loginUser);
    }
}
