package com.example.studyquiz.vo;

import lombok.Data;

import java.util.List;

@Data
public class StatsOverviewVO {

    private long totalPractices;
    private long gradedCount;
    private long doingCount;
    private long totalQuestions;
    private long totalCorrect;
    /** 正确率百分比，保留两位小数，例如 85.71 */
    private double accuracyRate;
    private List<KnowledgeStatVO> knowledgeStats;
}
