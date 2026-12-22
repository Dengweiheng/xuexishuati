package com.example.studyquiz.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class WrongQuestionVO {

    private Long id;
    private Long questionId;
    private String questionCode;
    private String knowledgeTag;
    private String title;

    @JsonIgnore
    private String optionsJson;

    private Map<String, String> options;
    private String correctAnswer;
    private String analysis;
    private Integer score;
    private Integer wrongCount;
    private String lastWrongAnswer;
    private String status;
    private LocalDateTime updateTime;
}
