package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-24 20:38
 * @Description: 生成问题记录。按咨询编号和类型保存进料、出料等分类问题，供前端或 Coze 流程读取。
 * @Version: 1.0
 */
@Data
@TableName("generate_question")
public class GenerateQuestion implements Serializable {


    /** 问题主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 关联 Consulation.consulNo 的咨询编号。 */
    private String consulNo;

    /** 生成的问题文本。 */
    private String question;

    /** 问题类型，例如 feed、discharge 或业务侧约定的中文分类。 */
    private String type;

}
