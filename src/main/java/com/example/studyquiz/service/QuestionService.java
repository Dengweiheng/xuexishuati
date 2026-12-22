package com.example.studyquiz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.studyquiz.common.BusinessException;
import com.example.studyquiz.common.OptionsJson;
import com.example.studyquiz.common.PageParams;
import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.dto.QuestionRequest;
import com.example.studyquiz.entity.KnowledgeTag;
import com.example.studyquiz.entity.Question;
import com.example.studyquiz.mapper.KnowledgeTagMapper;
import com.example.studyquiz.mapper.QuestionMapper;
import com.example.studyquiz.vo.QuestionVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private static final List<String> OPTION_KEYS = List.of("A", "B", "C", "D");

    private final QuestionMapper questionMapper;
    private final KnowledgeTagMapper knowledgeTagMapper;
    private final QuestionCacheService questionCacheService;

    /** G1 单查：先查缓存，未命中查库并回填 */
    public QuestionVO getById(Long id) {
        QuestionVO cached = questionCacheService.get(id);
        if (cached != null) {
            return cached;
        }
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(404, "题目不存在或已删除");
        }
        QuestionVO vo = toVO(question);
        questionCacheService.put(vo);
        return vo;
    }

    /** G1 列表：PageHelper 分页 + 知识点/关键字筛选 */
    public PageResult<QuestionVO> page(int pageNum, int pageSize, String tag, String keyword) {
        PageParams.validate(pageNum, pageSize);
        String tagValue = trimToNull(tag);
        String keywordValue = trimToNull(keyword);

        PageHelper.startPage(pageNum, pageSize);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(StringUtils.hasText(tagValue), Question::getKnowledgeTag, tagValue)
                .and(StringUtils.hasText(keywordValue), w -> w
                        .like(Question::getTitle, keywordValue)
                        .or().like(Question::getQuestionCode, keywordValue)
                        .or().like(Question::getKnowledgeTag, keywordValue))
                .orderByDesc(Question::getId);
        List<Question> questions = questionMapper.selectList(wrapper);
        PageInfo<Question> pageInfo = new PageInfo<>(questions);
        List<QuestionVO> list = questions.stream().map(this::toVO).toList();
        return PageResult.of(pageInfo, list);
    }

    /** 返回知识点标签名称（来自知识点档案，按排序号升序） */
    public List<String> listTags() {
        return knowledgeTagMapper.selectList(new LambdaQueryWrapper<KnowledgeTag>()
                        .orderByAsc(KnowledgeTag::getSortNo)
                        .orderByAsc(KnowledgeTag::getId))
                .stream()
                .map(KnowledgeTag::getTagName)
                .filter(StringUtils::hasText)
                .toList();
    }

    /** G2 新增（仅管理员） */
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO create(QuestionRequest request) {
        Question question = new Question();
        applyRequest(question, request);
        Long exists = questionMapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getQuestionCode, question.getQuestionCode()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "题目编号已存在：" + question.getQuestionCode());
        }
        questionMapper.insert(question);
        Question saved = questionMapper.selectById(question.getId());
        return toVO(saved);
    }

    /** G2 更新（仅管理员），更新后删除缓存 */
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO update(Long id, QuestionRequest request) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(404, "题目不存在或已删除");
        }
        applyRequest(question, request);
        Long exists = questionMapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getQuestionCode, question.getQuestionCode())
                .ne(Question::getId, id));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "题目编号已存在：" + question.getQuestionCode());
        }
        if (questionMapper.updateById(question) == 0) {
            throw new BusinessException(404, "题目不存在或已删除");
        }
        questionCacheService.evict(id);
        Question updated = questionMapper.selectById(id);
        if (updated == null) {
            throw new BusinessException(404, "题目不存在或已删除");
        }
        return toVO(updated);
    }

    /** G2 单个逻辑删除（仅管理员），删除后清理缓存 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        int rows = questionMapper.deleteById(id);
        if (rows == 0) {
            throw new BusinessException(404, "题目不存在或已删除");
        }
        questionCacheService.evict(id);
    }

    /** G2 批量逻辑删除（仅管理员） */
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(400, "请选择要删除的题目");
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            throw new BusinessException(400, "请选择要删除的题目");
        }
        if (distinctIds.size() > 200) {
            throw new BusinessException(400, "一次最多批量删除 200 道题目");
        }
        int rows = questionMapper.delete(new LambdaQueryWrapper<Question>().in(Question::getId, distinctIds));
        if (rows == 0) {
            throw new BusinessException(404, "未找到可删除的题目");
        }
        distinctIds.forEach(questionCacheService::evict);
        return rows;
    }

    private void applyRequest(Question question, QuestionRequest request) {
        String answer = request.getCorrectAnswer() == null ? "" : request.getCorrectAnswer().trim().toUpperCase();
        if (!OPTION_KEYS.contains(answer)) {
            throw new BusinessException(400, "正确答案只能为 A/B/C/D");
        }
        Map<String, String> options = new LinkedHashMap<>();
        for (String key : OPTION_KEYS) {
            String value = request.getOptions() == null ? null : request.getOptions().get(key);
            if (!StringUtils.hasText(value)) {
                throw new BusinessException(400, "选项 " + key + " 不能为空");
            }
            options.put(key, value.trim());
        }
        String tagName = request.getKnowledgeTag().trim();
        Long tagExists = knowledgeTagMapper.selectCount(new LambdaQueryWrapper<KnowledgeTag>()
                .eq(KnowledgeTag::getTagName, tagName));
        if (tagExists == null || tagExists == 0) {
            throw new BusinessException(400, "知识点标签不存在，请先在知识点管理中维护：" + tagName);
        }
        question.setQuestionCode(request.getQuestionCode().trim());
        question.setKnowledgeTag(tagName);
        question.setTitle(request.getTitle().trim());
        question.setOptionsJson(OptionsJson.toJson(options));
        question.setCorrectAnswer(answer);
        question.setAnalysis(request.getAnalysis() == null ? "" : request.getAnalysis().trim());
        question.setScore(request.getScore() == null ? 10 : request.getScore());
    }

    private QuestionVO toVO(Question question) {
        QuestionVO vo = new QuestionVO();
        vo.setId(question.getId());
        vo.setQuestionCode(question.getQuestionCode());
        vo.setKnowledgeTag(question.getKnowledgeTag());
        vo.setTitle(question.getTitle());
        vo.setOptions(OptionsJson.parse(question.getOptionsJson()));
        vo.setCorrectAnswer(question.getCorrectAnswer());
        vo.setAnalysis(question.getAnalysis());
        vo.setScore(question.getScore());
        vo.setCreateTime(question.getCreateTime());
        vo.setUpdateTime(question.getUpdateTime());
        return vo;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
