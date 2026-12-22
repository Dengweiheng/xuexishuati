package com.example.studyquiz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 组卷请求：questionIds 非空时按指定题目组卷；否则按 knowledgeTag 随机抽题。
 */
@Data
public class CreatePracticeRequest {

    @Size(max = 100, message = "练习名称不能超过 100 个字符")
    private String title;

    @Size(max = 50, message = "知识点标签不能超过 50 个字符")
    private String knowledgeTag;

    private List<@NotNull(message = "题目 ID 不能为空") Long> questionIds;

    @Min(value = 1, message = "抽题数量至少为 1")
    @Max(value = 50, message = "抽题数量不能超过 50")
    private Integer count;

    @Min(value = 1, message = "限时时长至少为 1 分钟")
    @Max(value = 180, message = "限时时长不能超过 180 分钟")
    private Integer durationMinutes;
}
