package com.example.studyquiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.studyquiz.entity.PracticeRecord;
import com.example.studyquiz.vo.KnowledgeStatVO;
import com.example.studyquiz.vo.PracticeDetailVO;
import com.example.studyquiz.vo.PracticeRecordVO;
import com.example.studyquiz.vo.StatsOverviewVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PracticeRecordMapper extends BaseMapper<PracticeRecord> {

    /** G4：一条 LEFT JOIN + collection 查询主单及全部明细快照 */
    PracticeDetailVO selectPracticeDetailById(@Param("id") Long id);

    /** G5：状态 / 时间区间 / 关键字组合筛选，配合 PageHelper 分页 */
    List<PracticeRecordVO> selectPracticePage(@Param("userId") Long userId,
                                              @Param("status") String status,
                                              @Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime,
                                              @Param("keyword") String keyword);

    /** 未开始 -> 答题中（CAS） */
    int casStart(@Param("id") Long id, @Param("userId") Long userId);

    /** 答题中 -> 已提交（CAS，同时校验未超时） */
    int casSubmit(@Param("id") Long id, @Param("userId") Long userId);

    /** 答题中且已超时 -> 已过期（CAS） */
    int casExpireIfTimeout(@Param("id") Long id, @Param("userId") Long userId);

    /** 定时任务：批量把超时的答题中记录置为已过期 */
    int expireTimeoutPractices();

    /** 已提交 -> 已批改，写入得分与答对题数 */
    int updateGradedResult(@Param("id") Long id,
                           @Param("userScore") Integer userScore,
                           @Param("correctCount") Integer correctCount);

    /** 统计 SQL 1：总体练习次数、已批改练习数、答题数与答对数 */
    StatsOverviewVO selectOverview(@Param("userId") Long userId);

    /** 统计 SQL 2：按知识点分组的正确率 */
    List<KnowledgeStatVO> selectKnowledgeStats(@Param("userId") Long userId);
}
