package com.example.studyquiz.service;

import com.example.studyquiz.vo.QuestionVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;

/**
 * 题目详情缓存（Cache-Aside）：
 * 读：先查 Redis，未命中查数据库并回填，TTL 30 分钟；
 * 写：更新或删除题目后删除对应缓存键。
 * Redis 不可用时自动降级为直接查数据库，不影响主流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionCacheService {

    private static final String KEY_PREFIX = "quiz:question:";
    private static final Duration TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public QuestionVO get(Long id) {
        try {
            String json = redisTemplate.opsForValue().get(KEY_PREFIX + id);
            if (!StringUtils.hasText(json)) {
                return null;
            }
            return objectMapper.readValue(json, QuestionVO.class);
        } catch (Exception e) {
            log.warn("读取题目缓存失败，降级查询数据库: id={}, reason={}", id, e.getMessage());
            return null;
        }
    }

    public void put(QuestionVO question) {
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + question.getId(),
                    objectMapper.writeValueAsString(question), TTL);
        } catch (Exception e) {
            log.warn("写入题目缓存失败: id={}, reason={}", question.getId(), e.getMessage());
        }
    }

    public void evict(Long id) {
        try {
            redisTemplate.delete(KEY_PREFIX + id);
        } catch (Exception e) {
            log.warn("删除题目缓存失败: id={}, reason={}", id, e.getMessage());
        }
    }
}
