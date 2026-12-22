package com.example.studyquiz.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeTagVO {

    private Long id;
    private String tagName;
    private String description;
    private Integer sortNo;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
