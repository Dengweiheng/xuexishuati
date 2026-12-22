package com.example.studyquiz.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class BatchDeleteRequest {

    @NotEmpty(message = "请选择要删除的题目")
    private List<@NotNull(message = "题目 ID 不能为空") Long> ids;
}
