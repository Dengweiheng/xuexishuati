package com.example.studyquiz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.studyquiz.common.BusinessException;
import com.example.studyquiz.dto.TagRequest;
import com.example.studyquiz.entity.KnowledgeTag;
import com.example.studyquiz.entity.Question;
import com.example.studyquiz.mapper.KnowledgeTagMapper;
import com.example.studyquiz.mapper.QuestionMapper;
import com.example.studyquiz.vo.KnowledgeTagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class KnowledgeTagService {

    private final KnowledgeTagMapper knowledgeTagMapper;
    private final QuestionMapper questionMapper;
    private final QuestionCacheService questionCacheService;

    public List<KnowledgeTagVO> list() {
        return knowledgeTagMapper.selectList(new LambdaQueryWrapper<KnowledgeTag>()
                        .orderByAsc(KnowledgeTag::getSortNo)
                        .orderByAsc(KnowledgeTag::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public KnowledgeTagVO create(TagRequest request) {
        KnowledgeTag tag = new KnowledgeTag();
        applyRequest(tag, request);
        Long exists = knowledgeTagMapper.selectCount(new LambdaQueryWrapper<KnowledgeTag>()
                .eq(KnowledgeTag::getTagName, tag.getTagName()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "知识点名称已存在：" + tag.getTagName());
        }
        knowledgeTagMapper.insert(tag);
        return toVO(knowledgeTagMapper.selectById(tag.getId()));
    }

    /**
     * 更新知识点。若改名，同步更新该知识点下未删除题目的标签，并清理对应题目详情缓存。
     */
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeTagVO update(Long id, TagRequest request) {
        KnowledgeTag tag = knowledgeTagMapper.selectById(id);
        if (tag == null) {
            throw new BusinessException(404, "知识点不存在或已删除");
        }
        String oldName = tag.getTagName();
        applyRequest(tag, request);
        String newName = tag.getTagName();

        if (!oldName.equals(newName)) {
            Long exists = knowledgeTagMapper.selectCount(new LambdaQueryWrapper<KnowledgeTag>()
                    .eq(KnowledgeTag::getTagName, newName)
                    .ne(KnowledgeTag::getId, id));
            if (exists != null && exists > 0) {
                throw new BusinessException(409, "知识点名称已存在：" + newName);
            }
            List<Long> questionIds = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                            .select(Question::getId)
                            .eq(Question::getKnowledgeTag, oldName))
                    .stream().map(Question::getId).toList();
            if (knowledgeTagMapper.updateById(tag) == 0) {
                throw new BusinessException(404, "知识点不存在或已删除");
            }
            if (!questionIds.isEmpty()) {
                questionMapper.update(null, new LambdaUpdateWrapper<Question>()
                        .eq(Question::getKnowledgeTag, oldName)
                        .set(Question::getKnowledgeTag, newName));
                questionIds.forEach(questionCacheService::evict);
            }
        } else if (knowledgeTagMapper.updateById(tag) == 0) {
            throw new BusinessException(404, "知识点不存在或已删除");
        }
        KnowledgeTag updated = knowledgeTagMapper.selectById(id);
        if (updated == null) {
            throw new BusinessException(404, "知识点不存在或已删除");
        }
        return toVO(updated);
    }

    /** 逻辑删除知识点；该知识点下仍有未删除题目时禁止删除 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        KnowledgeTag tag = knowledgeTagMapper.selectById(id);
        if (tag == null) {
            throw new BusinessException(404, "知识点不存在或已删除");
        }
        Long questionCount = questionMapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getKnowledgeTag, tag.getTagName()));
        if (questionCount != null && questionCount > 0) {
            throw new BusinessException(409, "该知识点下仍有 " + questionCount + " 道题目，无法删除");
        }
        knowledgeTagMapper.deleteById(id);
    }

    private void applyRequest(KnowledgeTag tag, TagRequest request) {
        tag.setTagName(request.getTagName().trim());
        tag.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        tag.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
    }

    private KnowledgeTagVO toVO(KnowledgeTag tag) {
        KnowledgeTagVO vo = new KnowledgeTagVO();
        vo.setId(tag.getId());
        vo.setTagName(tag.getTagName());
        vo.setDescription(tag.getDescription());
        vo.setSortNo(tag.getSortNo());
        vo.setCreateTime(tag.getCreateTime());
        vo.setUpdateTime(tag.getUpdateTime());
        return vo;
    }
}
