package com.example.studyquiz.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.util.Map;

@Data
public class PracticeItemVO {

    private Long id;
    private Long questionId;
    private Integer sortNo;
    private String title;
    private Map<String, String> options;

    /** 仅用于内部 JSON 解析，不直接输出给前端 */
    @JsonIgnore
    private String optionsJson;

    private Integer score;
    private String userAnswer;
    private Integer isCorrect;

    /** 以下两项仅在练习状态为 GRADED 时返回 */
    private String correctAnswer;
    private String analysis;
}
