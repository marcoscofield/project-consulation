package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:28
 * @Description: 咨询问答明细表。一个咨询编号下可以包含多个问题，每个问题也可能产生多次回答和判定。
 * @Version: 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("consulation_detail")
public class ConsulationDetail {

    /** 问答明细主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 关联 Consulation.consulNo 的咨询编号。 */
    private String consulNo;


    /** Coze 工作流或前端提交的咨询问题。 */
    private String question;


    /** 针对问题生成或填写的回答内容。 */
    private String answer;

    /** 大模型针对该问题和回答给出的判定依据或补充建议。 */
    private String advice;


    /** 最新一轮回答是否通过，通常取值为“通过”或“不通过”。 */
    private String isPass;

    /** 当前问题是否发生二次或多次回复，通常取值为“是”或“否”。 */
    private String isSecondAnswer;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr;





}
