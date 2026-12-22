package com.example.studyquiz.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("practice_record")
public class PracticeRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String practiceNo;

    private Long userId;

    private String title;

    private String knowledgeTag;

    private Integer totalCount;

    private Integer totalScore;

    private Integer userScore;

    private Integer correctCount;

    /** NOT_STARTED / DOING / SUBMITTED / GRADED / EXPIRED */
    private String status;

    private Integer durationMinutes;

    private LocalDateTime startTime;

    private LocalDateTime deadline;

    private LocalDateTime submitTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}
