package com.example.studyquiz.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PracticeDetailVO {

    private Long id;
    private String practiceNo;
    private Long userId;
    private String title;
    private String knowledgeTag;
    private Integer totalCount;
    private Integer totalScore;
    private Integer userScore;
    private Integer correctCount;
    private String status;
    private Integer durationMinutes;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
    private LocalDateTime submitTime;
    private LocalDateTime createTime;
    private List<PracticeItemVO> items;
}
