package com.example.studyquiz.controller;

import com.example.studyquiz.auth.AuthInterceptor;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.common.RequireRole;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.service.WrongQuestionService;
import com.example.studyquiz.vo.WrongQuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wrong-questions")
@RequiredArgsConstructor
public class WrongQuestionController {

    private final WrongQuestionService wrongQuestionService;

    /** 我的错题本（分页 + 状态/知识点/关键字筛选） */
    @GetMapping
    public Result<PageResult<WrongQuestionVO>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String keyword,
            @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        return Result.ok(wrongQuestionService.page(user, pageNum, pageSize, status, tag, keyword));
    }

    /** 标记错题为已掌握（教研审核员只读，不可操作） */
    @PutMapping("/{id}/master")
    @RequireRole({Role.ADMIN, Role.STUDENT})
    public Result<Void> master(@PathVariable Long id,
                               @RequestAttribute(AuthInterceptor.REQUEST_USER_KEY) LoginUser user) {
        wrongQuestionService.master(user, id);
        return Result.ok();
    }
}
