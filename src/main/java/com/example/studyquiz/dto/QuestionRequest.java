package com.example.studyquiz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Map;

/**
 * 题目新增/更新请求。options 需包含 A/B/C/D 四个非空选项。
 */
@Data
public class QuestionRequest {

    @NotBlank(message = "题目编号不能为空")
    @Size(max = 40, message = "题目编号不能超过 40 个字符")
    private String questionCode;

    @NotBlank(message = "知识点标签不能为空")
    @Size(max = 50, message = "知识点标签不能超过 50 个字符")
    private String knowledgeTag;

    @NotBlank(message = "题干不能为空")
    @Size(max = 500, message = "题干不能超过 500 个字符")
    private String title;

    @NotEmpty(message = "选项不能为空")
    private Map<String, String> options;

    @NotBlank(message = "正确答案不能为空")
    private String correctAnswer;

    @Size(max = 1000, message = "答案解析不能超过 1000 个字符")
    private String analysis;

    @Min(value = 1, message = "分值必须大于 0")
    @Max(value = 100, message = "分值不能超过 100")
    private Integer score;
}
