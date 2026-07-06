package com.project.consulation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Dify 工作流每轮问答报告快照。
 */
@Data
@TableName("dify_report")
public class DifyReport {

    /** 报告记录主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Dify 会话 ID。 */
    private String conversationId;

    /** Dify 用户 ID。 */
    private String userId;

    /** 后端咨询编号，用于关联 B 端咨询主记录和问答明细。 */
    private String consulNo;

    /** 客户本轮输入内容。 */
    private String customerMessage;

    /** LLM 面向客户的回复内容。 */
    private String customerReply;

    /** LLM 最终展示给客户的回复内容。 */
    private String displayReply;

    /** 本轮问答过程报告记录 JSON。 */
    private String reportRecord;

    /** 完整状态对象 JSON。 */
    private String state;

    /** 推理摘要 JSON。 */
    private String reasoningSummary;

    /** 决策对象 JSON。 */
    private String decision;

    /** 当前工作流状态。 */
    private String flowStatus;

    /** 当前问题编号。 */
    private String currentQ;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;
}
