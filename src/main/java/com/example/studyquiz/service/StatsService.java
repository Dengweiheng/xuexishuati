package com.example.studyquiz.service;

import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.mapper.PracticeRecordMapper;
import com.example.studyquiz.vo.KnowledgeStatVO;
import com.example.studyquiz.vo.StatsOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final PracticeRecordMapper practiceRecordMapper;

    /**
     * 学员只能查看自己的统计；管理员不传 userId 时查看全站统计，传 userId 时查看指定学员。
     */
    public StatsOverviewVO overview(LoginUser user, Long userId) {
        Long targetUserId;
        if (Role.canViewAll(user.getRole())) {
            targetUserId = userId;
        } else {
            targetUserId = user.getId();
        }

        StatsOverviewVO overview = practiceRecordMapper.selectOverview(targetUserId);
        if (overview == null) {
            overview = new StatsOverviewVO();
        }
        overview.setAccuracyRate(rate(overview.getTotalCorrect(), overview.getTotalQuestions()));

        List<KnowledgeStatVO> stats = practiceRecordMapper.selectKnowledgeStats(targetUserId);
        if (stats == null) {
            stats = new ArrayList<>();
        }
        for (KnowledgeStatVO stat : stats) {
            stat.setAccuracyRate(rate(stat.getTotalCorrect(), stat.getTotalQuestions()));
        }
        overview.setKnowledgeStats(stats);
        return overview;
    }

    private double rate(long correct, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round(correct * 10000.0 / total) / 100.0;
    }
}
