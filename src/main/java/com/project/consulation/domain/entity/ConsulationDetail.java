package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.project.consulation.config.JsonTextDeserializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:28
 * @Description: 咨询问答明细表。每条记录对应 Dify 工作流完成一次大模型回复后的结构化结果。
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

    /** Dify 系统会话 ID，对应 sys.conversation_id。 */
    @JsonProperty("conversation_id")
    @JsonAlias("conversationId")
    private String conversationId;

    /** Dify 系统用户 ID，对应 sys.user_id。 */
    @JsonProperty("user_id")
    @JsonAlias("userId")
    private String userId;

    /** 本轮模型处理的问题编号，例如 Q1。 */
    @JsonProperty("question_code")
    @JsonAlias("questionCode")
    private String questionCode;

    /** 本轮结束后 Dify state.current_q 的值。 */
    @JsonProperty("current_q")
    @JsonAlias("currentQ")
    private String currentQ;

    /** 本轮序号，对应 report_record.turn_no 或 state.turn_no。 */
    @JsonProperty("turn_no")
    @JsonAlias("turnNo")
    private Integer turnNo;

    /** 本轮结束后的工作流状态。 */
    @JsonProperty("flow_status")
    @JsonAlias("flowStatus")
    private String flowStatus;

    /** 客户本轮输入内容。 */
    @JsonProperty("customer_message")
    @JsonAlias("customerMessage")
    private String customerMessage;

    /** LLM 面向客户的回复内容。 */
    @JsonProperty("customer_reply")
    @JsonAlias("customerReply")
    private String customerReply;

    /** LLM 输出的完整状态对象，按原始 JSON 保存。 */
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String state;

    /** LLM 输出的推理摘要对象，按原始 JSON 保存。 */
    @JsonProperty("reasoning_summary")
    @JsonAlias("reasoningSummary")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String reasoningSummary;

    /** 兼容旧 B 端：咨询问题；Dify 场景下通常为空，展示时通过 questionCode 关联 consulation_question。 */
    @JsonProperty("question")
    private String question;

    /** 兼容旧 B 端：客户回答，Dify 场景下默认取 customerMessage。 */
    @JsonProperty("answer")
    private String answer;

    /** 兼容旧 B 端：判定依据，Dify 场景下默认取 reasoningSummary。 */
    @JsonProperty("advice")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String advice;

    /** 兼容旧 B 端：是否通过，Dify 场景下由 DTO 入参中的 answer_status 或状态机信号归一化。 */
    @JsonProperty("is_pass")
    @JsonAlias("isPass")
    private String isPass;

    /** 兼容旧 B 端：是否多次回答，Dify 场景下由 DTO 入参中的 retry_count 或状态机澄清次数归一化。 */
    @JsonProperty("is_second_answer")
    @JsonAlias("isSecondAnswer")
    private String isSecondAnswer;

    /** AI 按题总结：该题回答汇总（咨询总结判定任务回写，存于该题最后一轮明细行）。 */
    private String aiSummary;

    /** AI 按题总结：结论（通过/不通过）。 */
    private String aiPass;

    /** AI 按题总结：判断依据。 */
    private String aiReason;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    @Builder.Default
    private Integer dr = 0;

}
