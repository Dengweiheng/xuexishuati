package com.example.studyquiz.common;

/**
 * 交卷时发现已超过截止时间。该异常不回滚“置为已过期”的更新。
 */
public class PracticeExpiredException extends BusinessException {

    public PracticeExpiredException(String message) {
        super(409, message);
    }
}
