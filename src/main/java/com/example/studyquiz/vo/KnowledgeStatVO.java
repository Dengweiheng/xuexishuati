package com.example.studyquiz.vo;

import lombok.Data;

@Data
public class KnowledgeStatVO {

    private String knowledgeTag;
    private long practiceCount;
    private long totalQuestions;
    private long totalCorrect;
    private double accuracyRate;
}
