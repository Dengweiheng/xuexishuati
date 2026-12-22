package com.example.studyquiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.studyquiz.entity.WrongQuestion;
import com.example.studyquiz.vo.WrongQuestionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {

    /** 错题本幂等写入：首次插入，重复答错则累计次数并重置为未掌握 */
    int upsertWrong(@Param("userId") Long userId,
                    @Param("questionId") Long questionId,
                    @Param("lastWrongAnswer") String lastWrongAnswer);

    /** 错题本分页列表，联查题目档案 */
    List<WrongQuestionVO> selectWrongPage(@Param("userId") Long userId,
                                          @Param("status") String status,
                                          @Param("tag") String tag,
                                          @Param("keyword") String keyword);
}
