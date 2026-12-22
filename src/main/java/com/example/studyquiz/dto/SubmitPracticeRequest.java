package com.example.studyquiz.dto;

import lombok.Data;

import java.util.Map;

/**
 * 交卷请求：answers 的 key 为 practice_item.id，value 为作答选项（A/B/C/D，未作答可省略或传空）。
 */
@Data
public class SubmitPracticeRequest {

    private Map<Long, String> answers;
}
