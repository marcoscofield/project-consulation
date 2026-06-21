package com.project.consulation.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.domain.entity.GenerateQuestion;
import com.project.consulation.mapper.GenerateQuestionMapper;
import com.project.consulation.service.GenerateQuestionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-24 20:43
 * @Description:
 * @Version: 1.0
 */
@Service
public class GenerateQuestionServiceImpl extends ServiceImpl<GenerateQuestionMapper, GenerateQuestion> implements GenerateQuestionService {

    @Resource
    private GenerateQuestionMapper generateQuestionMapper;

    @Override
    public List<GenerateQuestion> getListByConsulNoAndType(String consulNo, String type) {
        return generateQuestionMapper.selectList(new LambdaQueryWrapper<GenerateQuestion>().eq(GenerateQuestion::getConsulNo, consulNo).eq(GenerateQuestion::getType, type));
    }
}
