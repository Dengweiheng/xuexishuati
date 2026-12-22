package com.example.studyquiz.controller;

import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.common.RequireRole;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.dto.BatchDeleteRequest;
import com.example.studyquiz.dto.QuestionRequest;
import com.example.studyquiz.service.QuestionService;
import com.example.studyquiz.vo.QuestionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    /** G1：单个题目查询（Redis 缓存） */
    @GetMapping("/{id}")
    public Result<QuestionVO> getById(@PathVariable Long id) {
        return Result.ok(questionService.getById(id));
    }

    /** G1：题目列表（PageHelper 分页 + 知识点/关键字筛选） */
    @GetMapping
    public Result<PageResult<QuestionVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                               @RequestParam(defaultValue = "10") int pageSize,
                                               @RequestParam(required = false) String tag,
                                               @RequestParam(required = false) String keyword) {
        return Result.ok(questionService.page(pageNum, pageSize, tag, keyword));
    }

    /** 题库知识点标签列表 */
    @GetMapping("/tags")
    public Result<List<String>> tags() {
        return Result.ok(questionService.listTags());
    }

    /** G2：新增题目（仅管理员） */
    @PostMapping
    @RequireRole(Role.ADMIN)
    public Result<QuestionVO> create(@Valid @RequestBody QuestionRequest request) {
        return Result.ok(questionService.create(request));
    }

    /** G2：更新题目（仅管理员） */
    @PutMapping("/{id}")
    @RequireRole(Role.ADMIN)
    public Result<QuestionVO> update(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return Result.ok(questionService.update(id, request));
    }

    /** G2：单个逻辑删除（仅管理员） */
    @DeleteMapping("/{id}")
    @RequireRole(Role.ADMIN)
    public Result<Void> delete(@PathVariable Long id) {
        questionService.delete(id);
        return Result.ok();
    }

    /** G2：批量逻辑删除（仅管理员），请求体 {"ids":[1,2,3]} */
    @DeleteMapping("/batch")
    @RequireRole(Role.ADMIN)
    public Result<Integer> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok(questionService.batchDelete(request.getIds()));
    }
}
