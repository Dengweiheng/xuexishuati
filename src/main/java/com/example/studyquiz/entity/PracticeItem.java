package com.example.studyquiz.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("practice_item")
public class PracticeItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long practiceId;

    private Long questionId;

    private Integer sortNo;

    private String titleSnapshot;

    private String optionsSnapshot;

    private String answerSnapshot;

    private String analysisSnapshot;

    private Integer scoreSnapshot;

    private String userAnswer;

    /** 0 错 / 1 对 / NULL 未批改 */
    private Integer isCorrect;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}
