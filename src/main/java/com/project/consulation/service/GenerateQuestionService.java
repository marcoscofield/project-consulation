package com.project.consulation.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.domain.entity.GenerateQuestion;

import java.util.List;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-24 20:43
 * @Description:
 * @Version: 1.0
 */
public interface GenerateQuestionService extends IService<GenerateQuestion> {


    /**
     * 根据咨询编号和类型获取问题列表
     * @param consulNo 咨询编号
     * @param type 类型：进料   出料
     * @return
     */
    List<GenerateQuestion> getListByConsulNoAndType(String consulNo, String  type);
}
