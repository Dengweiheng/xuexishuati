package com.example.studyquiz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.BusinessException;
import com.example.studyquiz.common.OptionsJson;
import com.example.studyquiz.common.PageParams;
import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.common.PracticeExpiredException;
import com.example.studyquiz.common.PracticeStatus;
import com.example.studyquiz.common.Role;
import com.example.studyquiz.dto.CreatePracticeRequest;
import com.example.studyquiz.dto.SubmitPracticeRequest;
import com.example.studyquiz.entity.PracticeItem;
import com.example.studyquiz.entity.PracticeRecord;
import com.example.studyquiz.entity.Question;
import com.example.studyquiz.mapper.PracticeItemMapper;
import com.example.studyquiz.mapper.PracticeRecordMapper;
import com.example.studyquiz.mapper.QuestionMapper;
import com.example.studyquiz.mapper.WrongQuestionMapper;
import com.example.studyquiz.vo.PracticeDetailVO;
import com.example.studyquiz.vo.PracticeItemVO;
import com.example.studyquiz.vo.PracticeRecordVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PracticeService {

    private static final List<String> OPTION_KEYS = List.of("A", "B", "C", "D");
    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PracticeRecordMapper practiceRecordMapper;
    private final PracticeItemMapper practiceItemMapper;
    private final QuestionMapper questionMapper;
    private final WrongQuestionMapper wrongQuestionMapper;

    /**
     * G3：组卷生成练习单。服务端重算总题数与总分，并写入题目/选项/答案/解析/分值快照。
     */
    @Transactional(rollbackFor = Exception.class)
    public PracticeDetailVO create(CreatePracticeRequest request, LoginUser user) {
        List<Question> selected = new ArrayList<>();
        String knowledgeTag;
        String title;
        int duration = request.getDurationMinutes() == null ? 10 : request.getDurationMinutes();

        if (request.getQuestionIds() != null && !request.getQuestionIds().isEmpty()) {
            List<Long> ids = request.getQuestionIds().stream()
                    .filter(Objects::nonNull).distinct().toList();
            if (ids.isEmpty()) {
                throw new BusinessException(400, "题目 ID 列表不能为空");
            }
            if (ids.size() > 50) {
                throw new BusinessException(400, "一次练习最多包含 50 道题目");
            }
            Map<Long, Question> questionMap = questionMapper.selectByIds(ids).stream()
                    .collect(Collectors.toMap(Question::getId, Function.identity()));
            for (Long id : ids) {
                Question question = questionMap.get(id);
                if (question == null) {
                    throw new BusinessException(400, "题目不存在或已删除：id=" + id);
                }
                selected.add(question);
            }
            knowledgeTag = StringUtils.hasText(request.getKnowledgeTag()) ? request.getKnowledgeTag().trim() : "综合";
            title = StringUtils.hasText(request.getTitle()) ? request.getTitle().trim() : knowledgeTag + "练习";
        } else {
            if (!StringUtils.hasText(request.getKnowledgeTag())) {
                throw new BusinessException(400, "请选择知识点，或通过 questionIds 指定题目");
            }
            knowledgeTag = request.getKnowledgeTag().trim();
            int count = request.getCount() == null ? 5 : request.getCount();
            List<Question> pool = new ArrayList<>(questionMapper.selectList(new LambdaQueryWrapper<Question>()
                    .eq(Question::getKnowledgeTag, knowledgeTag)));
            if (pool.isEmpty()) {
                throw new BusinessException(400, "该知识点暂无题目：" + knowledgeTag);
            }
            if (pool.size() < count) {
                throw new BusinessException(400, "该知识点题目不足，当前共 " + pool.size() + " 题");
            }
            Collections.shuffle(pool);
            selected.addAll(pool.subList(0, count));
            title = StringUtils.hasText(request.getTitle()) ? request.getTitle().trim() : knowledgeTag + "练习";
        }

        int totalScore = selected.stream().mapToInt(q -> q.getScore() == null ? 0 : q.getScore()).sum();
        PracticeRecord record = new PracticeRecord();
        record.setPracticeNo(generatePracticeNo());
        record.setUserId(user.getId());
        record.setTitle(title);
        record.setKnowledgeTag(knowledgeTag);
        record.setTotalCount(selected.size());
        record.setTotalScore(totalScore);
        record.setUserScore(0);
        record.setCorrectCount(0);
        record.setStatus(PracticeStatus.NOT_STARTED);
        record.setDurationMinutes(duration);
        practiceRecordMapper.insert(record);

        int sortNo = 1;
        for (Question question : selected) {
            PracticeItem item = new PracticeItem();
            item.setPracticeId(record.getId());
            item.setQuestionId(question.getId());
            item.setSortNo(sortNo++);
            item.setTitleSnapshot(question.getTitle());
            item.setOptionsSnapshot(question.getOptionsJson());
            item.setAnswerSnapshot(question.getCorrectAnswer());
            item.setAnalysisSnapshot(question.getAnalysis() == null ? "" : question.getAnalysis());
            item.setScoreSnapshot(question.getScore());
            practiceItemMapper.insert(item);
        }
        return getDetail(record.getId(), user);
    }

    /** G4：多表联查详情；仅本人或管理员可见；未批改前隐藏正确答案与解析 */
    public PracticeDetailVO getDetail(Long id, LoginUser user) {
        PracticeDetailVO detail = practiceRecordMapper.selectPracticeDetailById(id);
        if (detail == null) {
            throw new BusinessException(404, "练习单不存在或已删除");
        }
        if (!Role.canViewAll(user.getRole()) && !Objects.equals(detail.getUserId(), user.getId())) {
            throw new BusinessException(403, "无权查看他人的练习单");
        }
        prepareDetail(detail);
        return detail;
    }

    /** G5：分页与状态/时间区间/关键字组合筛选；学员仅看本人，管理员看全部 */
    public PageResult<PracticeRecordVO> page(LoginUser user, int pageNum, int pageSize,
                                             String status, String startTime, String endTime, String keyword) {
        PageParams.validate(pageNum, pageSize);
        String statusValue = StringUtils.hasText(status) ? status.trim().toUpperCase() : null;
        if (statusValue != null && !PracticeStatus.isValid(statusValue)) {
            throw new BusinessException(400, "status 取值不合法，应为 NOT_STARTED/DOING/SUBMITTED/GRADED/EXPIRED");
        }
        LocalDateTime start = parseDateTime(startTime, false);
        LocalDateTime end = parseDateTime(endTime, true);
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException(400, "开始时间不能晚于结束时间");
        }
        String keywordValue = StringUtils.hasText(keyword) ? keyword.trim() : null;
        Long userId = Role.canViewAll(user.getRole()) ? null : user.getId();

        PageHelper.startPage(pageNum, pageSize);
        List<PracticeRecordVO> list = practiceRecordMapper.selectPracticePage(
                userId, statusValue, start, end, keywordValue);
        PageInfo<PracticeRecordVO> pageInfo = new PageInfo<>(list);
        return PageResult.of(pageInfo, list);
    }

    /** G6：未开始 -> 答题中；计算截止时间；越序/重复开始被拦截 */
    @Transactional(rollbackFor = Exception.class)
    public PracticeDetailVO start(Long id, LoginUser user) {
        PracticeRecord record = practiceRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(404, "练习单不存在或已删除");
        }
        if (!Objects.equals(record.getUserId(), user.getId())) {
            throw new BusinessException(403, "只能开始自己的练习");
        }
        int rows = practiceRecordMapper.casStart(id, user.getId());
        if (rows == 0) {
            PracticeRecord latest = practiceRecordMapper.selectById(id);
            String status = latest == null ? null : latest.getStatus();
            if (PracticeStatus.DOING.equals(status)) {
                throw new BusinessException(409, "练习已开始，请勿重复开始");
            }
            if (PracticeStatus.EXPIRED.equals(status)) {
                throw new BusinessException(409, "练习已过期，无法开始");
            }
            if (PracticeStatus.SUBMITTED.equals(status) || PracticeStatus.GRADED.equals(status)) {
                throw new BusinessException(409, "练习已提交，无法重新开始");
            }
            throw new BusinessException(409, "当前状态不允许开始答题");
        }
        return getDetail(id, user);
    }

    /**
     * G6：答题中 -> 已提交 -> 自动批改 -> 已批改。
     * 用条件更新（CAS）拦截并发重复提交；截止时间实时校验；答错写入错题本。
     */
    @Transactional(rollbackFor = Exception.class, noRollbackFor = PracticeExpiredException.class)
    public PracticeDetailVO submit(Long id, SubmitPracticeRequest request, LoginUser user) {
        PracticeRecord record = practiceRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(404, "练习单不存在或已删除");
        }
        if (!Objects.equals(record.getUserId(), user.getId())) {
            throw new BusinessException(403, "只能提交自己的练习");
        }
        String status = record.getStatus();
        if (PracticeStatus.NOT_STARTED.equals(status)) {
            throw new BusinessException(409, "请先开始答题");
        }
        if (PracticeStatus.EXPIRED.equals(status)) {
            throw new BusinessException(409, "练习已过期，无法提交");
        }
        if (PracticeStatus.SUBMITTED.equals(status) || PracticeStatus.GRADED.equals(status)) {
            throw new BusinessException(409, "请勿重复提交，练习已交卷");
        }
        if (!PracticeStatus.DOING.equals(status)) {
            throw new BusinessException(409, "当前状态不允许交卷");
        }

        List<PracticeItem> items = practiceItemMapper.selectList(new LambdaQueryWrapper<PracticeItem>()
                .eq(PracticeItem::getPracticeId, id)
                .orderByAsc(PracticeItem::getSortNo));
        Map<Long, PracticeItem> itemMap = items.stream()
                .collect(Collectors.toMap(PracticeItem::getId, Function.identity()));
        Map<Long, String> rawAnswers = request == null || request.getAnswers() == null
                ? Collections.emptyMap() : request.getAnswers();
        Map<Long, String> normalizedAnswers = new HashMap<>();
        for (Map.Entry<Long, String> entry : rawAnswers.entrySet()) {
            Long itemId = entry.getKey();
            if (itemId == null || !itemMap.containsKey(itemId)) {
                throw new BusinessException(400, "作答明细不属于该练习：itemId=" + itemId);
            }
            String answer = normalizeAnswer(entry.getValue());
            if (answer != null && !OPTION_KEYS.contains(answer)) {
                throw new BusinessException(400, "作答选项只能为 A/B/C/D");
            }
            normalizedAnswers.put(itemId, answer);
        }

        // 条件更新：只有 DOING 且未超过 deadline 才能流转到 SUBMITTED
        int rows = practiceRecordMapper.casSubmit(id, user.getId());
        if (rows == 0) {
            // 可能是刚好超时，尝试落为 EXPIRED；该异常不回滚过期更新
            int expired = practiceRecordMapper.casExpireIfTimeout(id, user.getId());
            if (expired > 0) {
                throw new PracticeExpiredException("练习已超时，无法提交");
            }
            PracticeRecord latest = practiceRecordMapper.selectById(id);
            if (latest != null && PracticeStatus.EXPIRED.equals(latest.getStatus())) {
                throw new BusinessException(409, "练习已过期，无法提交");
            }
            throw new BusinessException(409, "请勿重复提交，练习状态已变化");
        }

        int correctCount = 0;
        int userScore = 0;
        for (PracticeItem item : items) {
            String answer = normalizedAnswers.get(item.getId());
            boolean correct = answer != null && answer.equals(item.getAnswerSnapshot());
            practiceItemMapper.updateAnswerAndCorrect(item.getId(), answer, correct ? 1 : 0);
            if (correct) {
                correctCount++;
                userScore += item.getScoreSnapshot() == null ? 0 : item.getScoreSnapshot();
            } else {
                wrongQuestionMapper.upsertWrong(user.getId(), item.getQuestionId(), answer);
            }
        }
        int updated = practiceRecordMapper.updateGradedResult(id, userScore, correctCount);
        if (updated != 1) {
            throw new IllegalStateException("更新批改结果失败");
        }
        return getDetail(id, user);
    }

    /** 定时任务调用：把超时仍在答题中的练习单批量置为 EXPIRED */
    public int expireTimeoutPractices() {
        return practiceRecordMapper.expireTimeoutPractices();
    }

    private void prepareDetail(PracticeDetailVO detail) {
        if (detail.getItems() == null) {
            detail.setItems(new ArrayList<>());
        }
        boolean showAnswer = PracticeStatus.GRADED.equals(detail.getStatus());
        for (PracticeItemVO item : detail.getItems()) {
            item.setOptions(OptionsJson.parse(item.getOptionsJson()));
            if (!showAnswer) {
                item.setCorrectAnswer(null);
                item.setAnalysis(null);
            }
        }
    }

    private String normalizeAnswer(String answer) {
        if (!StringUtils.hasText(answer)) {
            return null;
        }
        return answer.trim().toUpperCase();
    }

    private LocalDateTime parseDateTime(String value, boolean endOfDay) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String text = value.trim();
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
                // 尝试下一种格式
            }
        }
        try {
            LocalDate date = LocalDate.parse(text, DATE_FORMATTER);
            return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "时间格式应为 yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd");
        }
    }

    private String generatePracticeNo() {
        return "PR" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
