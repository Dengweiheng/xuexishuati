package com.example.studyquiz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TagRequest {

    @NotBlank(message = "知识点名称不能为空")
    @Size(max = 50, message = "知识点名称不能超过 50 个字符")
    private String tagName;

    @Size(max = 200, message = "知识点说明不能超过 200 个字符")
    private String description;

    @Min(value = 0, message = "排序号不能小于 0")
    @Max(value = 9999, message = "排序号不能超过 9999")
    private Integer sortNo;
}
