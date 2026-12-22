package com.example.studyquiz.controller;

import com.example.studyquiz.auth.AuthInterceptor;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.service.StatsService;
import com.example.studyquiz.vo.StatsOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /**
     * 正确率与学习统计。
     * 学员固定查看本人；管理员默认查看全站，可用 userId 查看指定学员。
     */
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview(
            @RequestParam(required = false) Long userId,
            @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(statsService.overview(user, userId));
    }
}
