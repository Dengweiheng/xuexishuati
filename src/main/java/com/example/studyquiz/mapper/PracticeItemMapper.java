package com.example.studyquiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.studyquiz.entity.PracticeItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PracticeItemMapper extends BaseMapper<PracticeItem> {

    /** 批改单条明细：写入学员答案与对错标记 */
    int updateAnswerAndCorrect(@Param("id") Long id,
                               @Param("userAnswer") String userAnswer,
                               @Param("isCorrect") Integer isCorrect);
}
