package com.example.studyquiz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.BusinessException;
import com.example.studyquiz.dto.LoginRequest;
import com.example.studyquiz.entity.SysUser;
import com.example.studyquiz.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public LoginUser login(LoginRequest request) {
        String username = request.getUsername().trim();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("LIMIT 1"));
        if (user == null || !StringUtils.hasText(request.getPassword())
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        return new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }
}
