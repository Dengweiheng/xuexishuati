package com.example.studyquiz.controller;

import com.example.studyquiz.auth.AuthInterceptor;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.common.RequireRole;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.dto.CreatePracticeRequest;
import com.example.studyquiz.dto.SubmitPracticeRequest;
import com.example.studyquiz.service.PracticeService;
import com.example.studyquiz.vo.PracticeDetailVO;
import com.example.studyquiz.vo.PracticeRecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/practices")
@RequiredArgsConstructor
public class PracticeController {

    private final PracticeService practiceService;

    /** G3：组卷生成练习单（教研审核员只读，不可组卷） */
    @PostMapping
    @RequireRole({Role.ADMIN, Role.STUDENT})
    public Result<PracticeDetailVO> create(@Valid @RequestBody CreatePracticeRequest request,
                                           @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(practiceService.create(request, user));
    }

    /** G4：练习单详情（一次联查主单与题目快照明细） */
    @GetMapping("/{id}")
    public Result<PracticeDetailVO> detail(@PathVariable Long id,
                                           @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(practiceService.getDetail(id, user));
    }

    /** G5：练习单分页与状态/时间区间/关键字组合筛选 */
    @GetMapping
    public Result<PageResult<PracticeRecordVO>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String keyword,
            @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(practiceService.page(user, pageNum, pageSize, status, startTime, endTime, keyword));
    }

    /** G6：开始答题（未开始 -> 答题中）；仅本人且非只读角色可操作 */
    @PostMapping("/{id}/start")
    @RequireRole({Role.ADMIN, Role.STUDENT})
    public Result<PracticeDetailVO> start(@PathVariable Long id,
                                          @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(practiceService.start(id, user));
    }

    /** G6：交卷并自动批改（答题中 -> 已提交 -> 已批改）；仅本人且非只读角色可操作 */
    @PostMapping("/{id}/submit")
    @RequireRole({Role.ADMIN, Role.STUDENT})
    public Result<PracticeDetailVO> submit(@PathVariable Long id,
                                           @RequestBody(required = false) SubmitPracticeRequest request,
                                           @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(practiceService.submit(id, request, user));
    }
}
