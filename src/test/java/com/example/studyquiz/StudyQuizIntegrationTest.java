package com.example.studyquiz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 集成测试：权限拦截、G6 状态机与幂等、题库写操作校验。
 * 需要本地 MySQL 与 Redis 已启动；每个测试方法结束后事务回滚，不污染数据库。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudyQuizIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession login(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username, "password", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.role").isNotEmpty())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    private JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("data");
    }

    @Test
    @DisplayName("未登录 401；教研审核员只读，组卷/开始/交卷/错题标记/题库写接口均 403")
    void reviewerIsReadOnly() throws Exception {
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        MockHttpSession reviewer = login("reviewer");

        mockMvc.perform(get("/api/questions").session(reviewer)).andExpect(status().isOk());
        mockMvc.perform(get("/api/tags").session(reviewer)).andExpect(status().isOk());
        mockMvc.perform(get("/api/practices").session(reviewer)).andExpect(status().isOk());
        mockMvc.perform(get("/api/stats/overview").session(reviewer)).andExpect(status().isOk());

        mockMvc.perform(post("/api/practices").session(reviewer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"knowledgeTag\":\"SpringBoot\",\"count\":1,\"durationMinutes\":5}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(post("/api/practices/1/start").session(reviewer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/practices/1/submit").session(reviewer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":{}}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/wrong-questions/1/master").session(reviewer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/questions").session(reviewer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/tags").session(reviewer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("G6 状态机与幂等：越序交卷 409、重复开始 409、交卷自动批改、重复提交 409、错题写入")
    void practiceStateMachineAndIdempotency() throws Exception {
        MockHttpSession student = login("student");

        // 指定题库中的两道 SpringBoot 题（id=1、2，正确答案均为 A）组卷
        MvcResult createResult = mockMvc.perform(post("/api/practices").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"JUnit状态机测试\",\"questionIds\":[1,2],\"durationMinutes\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.totalScore").value(20))
                .andReturn();
        JsonNode practice = data(createResult);
        long practiceId = practice.get("id").asLong();
        long firstItemId = practice.get("items").get(0).get("id").asLong();
        long secondItemId = practice.get("items").get(1).get("id").asLong();

        // 未开始直接交卷 -> 409
        mockMvc.perform(post("/api/practices/" + practiceId + "/submit").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":{}}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // 开始答题 -> DOING；重复开始 -> 409
        mockMvc.perform(post("/api/practices/" + practiceId + "/start").session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DOING"))
                .andExpect(jsonPath("$.data.deadline").isNotEmpty());
        mockMvc.perform(post("/api/practices/" + practiceId + "/start").session(student))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("练习已开始，请勿重复开始"));

        // 交卷：第 1 题答对 A，第 2 题答错 B -> 得 10 分、答对 1 题
        Map<String, String> answers = new LinkedHashMap<>();
        answers.put(String.valueOf(firstItemId), "A");
        answers.put(String.valueOf(secondItemId), "B");
        String submitBody = objectMapper.writeValueAsString(Map.of("answers", answers));
        MvcResult submitResult = mockMvc.perform(post("/api/practices/" + practiceId + "/submit").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GRADED"))
                .andExpect(jsonPath("$.data.userScore").value(10))
                .andExpect(jsonPath("$.data.correctCount").value(1))
                .andExpect(jsonPath("$.data.items[0].correctAnswer").value("A"))
                .andReturn();
        JsonNode graded = data(submitResult);
        assertThat(graded.get("items").get(1).get("analysis").asText()).isNotBlank();

        // 重复提交 -> 409
        mockMvc.perform(post("/api/practices/" + practiceId + "/submit").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("请勿重复提交，练习已交卷"));

        // 答错的第 2 题写入错题本
        MvcResult wrongResult = mockMvc.perform(get("/api/wrong-questions?pageNum=1&pageSize=100").session(student))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode wrongData = data(wrongResult);
        assertThat(wrongData.get("total").asLong()).isGreaterThanOrEqualTo(1);
        boolean foundSecondQuestion = false;
        for (JsonNode item : wrongData.get("list")) {
            if (item.get("questionId").asLong() == 2L) {
                foundSecondQuestion = true;
                assertThat(item.get("status").asText()).isEqualTo("UNRESOLVED");
                assertThat(item.get("lastWrongAnswer").asText()).isEqualTo("B");
            }
        }
        assertThat(foundSecondQuestion).isTrue();
    }

    @Test
    @DisplayName("题库写操作仅管理员可用，重复题目编号 409，未维护知识点 400")
    void adminQuestionMaintenance() throws Exception {
        MockHttpSession admin = login("admin");
        String body = "{\"questionCode\":\"UT001\",\"knowledgeTag\":\"SpringBoot\",\"title\":\"JUnit 测试题\"," +
                "\"options\":{\"A\":\"a\",\"B\":\"b\",\"C\":\"c\",\"D\":\"d\"},\"correctAnswer\":\"A\"," +
                "\"analysis\":\"测试解析\",\"score\":5}";
        mockMvc.perform(post("/api/questions").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questionCode").value("UT001"));

        mockMvc.perform(post("/api/questions").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        String unknownTagBody = "{\"questionCode\":\"UT002\",\"knowledgeTag\":\"未维护知识点\",\"title\":\"JUnit 测试题\"," +
                "\"options\":{\"A\":\"a\",\"B\":\"b\",\"C\":\"c\",\"D\":\"d\"},\"correctAnswer\":\"A\",\"score\":5}";
        mockMvc.perform(post("/api/questions").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownTagBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }
}
