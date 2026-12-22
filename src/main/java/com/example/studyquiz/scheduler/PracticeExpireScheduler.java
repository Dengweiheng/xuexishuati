package com.example.studyquiz.scheduler;

import com.example.studyquiz.service.PracticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 限时交卷定时任务：每分钟扫描一次，把超时仍在答题中的练习单置为 EXPIRED。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PracticeExpireScheduler {

    private final PracticeService practiceService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void expireTimeoutPractices() {
        try {
            int rows = practiceService.expireTimeoutPractices();
            if (rows > 0) {
                log.info("定时任务已将 {} 份超时练习单置为 EXPIRED", rows);
            }
        } catch (Exception e) {
            log.error("超时练习单扫描失败", e);
        }
    }
}
