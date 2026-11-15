package com.project.consulation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 咨询问题字典表。
 *
 * <p>consulation_detail 只保存 question_code，查询展示时通过本表把 Q1-Q8 转成问题文案。</p>
 */
@Data
@TableName("consulation_question")
public class ConsulationQuestion {

    /** 问题字典主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 问题编号，例如 Q1。 */
    private String questionCode;

    /** 主题概括（报告对话原文分组标题，例如“客户与项目基本信息”）。 */
    private String questionTitle;

    /** 问题展示文案。 */
    private String questionText;

    /** 排序号，Q1=1。 */
    private Integer sortNo;

    /** 状态，ACTIVE 表示启用。 */
    private String status;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr = 0;
}
