package com.example.studyquiz.controller;

import com.example.studyquiz.common.RequireRole;
import com.example.studyquiz.common.Result;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.dto.TagRequest;
import com.example.studyquiz.service.KnowledgeTagService;
import com.example.studyquiz.vo.KnowledgeTagVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class KnowledgeTagController {

    private final KnowledgeTagService knowledgeTagService;

    /** 知识点标签列表（按排序号升序） */
    @GetMapping
    public Result<List<KnowledgeTagVO>> list() {
        return Result.ok(knowledgeTagService.list());
    }

    /** 新增知识点（仅管理员） */
    @PostMapping
    @RequireRole(Role.ADMIN)
    public Result<KnowledgeTagVO> create(@Valid @RequestBody TagRequest request) {
        return Result.ok(knowledgeTagService.create(request));
    }

    /** 更新知识点（仅管理员）；改名会同步更新该知识点下的题目 */
    @PutMapping("/{id}")
    @RequireRole(Role.ADMIN)
    public Result<KnowledgeTagVO> update(@PathVariable Long id, @Valid @RequestBody TagRequest request) {
        return Result.ok(knowledgeTagService.update(id, request));
    }

    /** 删除知识点（仅管理员）；知识点下仍有题目时返回 409 */
    @DeleteMapping("/{id}")
    @RequireRole(Role.ADMIN)
    public Result<Void> delete(@PathVariable Long id) {
        knowledgeTagService.delete(id);
        return Result.ok();
    }
}
