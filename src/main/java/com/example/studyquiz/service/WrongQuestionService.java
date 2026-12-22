package com.example.studyquiz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.studyquiz.auth.LoginUser;
import com.example.studyquiz.common.BusinessException;
import com.example.studyquiz.common.OptionsJson;
import com.example.studyquiz.common.PageParams;
import com.example.studyquiz.common.PageResult;
import com.example.studyquiz.common.WrongStatus;
import com.example.studyquiz.entity.WrongQuestion;
import com.example.studyquiz.mapper.WrongQuestionMapper;
import com.example.studyquiz.vo.WrongQuestionVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WrongQuestionService {

    private final WrongQuestionMapper wrongQuestionMapper;

    public PageResult<WrongQuestionVO> page(LoginUser user, int pageNum, int pageSize,
                                            String status, String tag, String keyword) {
        PageParams.validate(pageNum, pageSize);
        String statusValue = StringUtils.hasText(status) ? status.trim().toUpperCase() : null;
        if (statusValue != null && !WrongStatus.isValid(statusValue)) {
            throw new BusinessException(400, "status 取值不合法，应为 UNRESOLVED/MASTERED");
        }
        String tagValue = StringUtils.hasText(tag) ? tag.trim() : null;
        String keywordValue = StringUtils.hasText(keyword) ? keyword.trim() : null;

        PageHelper.startPage(pageNum, pageSize);
        List<WrongQuestionVO> list = wrongQuestionMapper.selectWrongPage(user.getId(), statusValue, tagValue, keywordValue);
        PageInfo<WrongQuestionVO> pageInfo = new PageInfo<>(list);
        list.forEach(item -> item.setOptions(OptionsJson.parse(item.getOptionsJson())));
        return PageResult.of(pageInfo, list);
    }

    /** 将当前用户的某条错题标记为已掌握 */
    public void master(LoginUser user, Long id) {
        boolean exists = wrongQuestionMapper.exists(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getId, id)
                .eq(WrongQuestion::getUserId, user.getId()));
        if (!exists) {
            throw new BusinessException(404, "错题记录不存在");
        }
        wrongQuestionMapper.update(null, new LambdaUpdateWrapper<WrongQuestion>()
                .eq(WrongQuestion::getId, id)
                .eq(WrongQuestion::getUserId, user.getId())
                .set(WrongQuestion::getStatus, WrongStatus.MASTERED));
    }
}
