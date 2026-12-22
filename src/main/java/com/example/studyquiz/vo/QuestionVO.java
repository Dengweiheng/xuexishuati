package com.example.studyquiz.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class QuestionVO {

    private Long id;
    private String questionCode;
    private String knowledgeTag;
    private String title;
    private Map<String, String> options;
    private String correctAnswer;
    private String analysis;
    private Integer score;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
