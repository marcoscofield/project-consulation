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

    /** LLM 最终展示给客户的回复内容。 */
    @JsonProperty("display_reply")
    @JsonAlias("displayReply")
    private String displayReply;

    /** report_record.customer_message_summary，客户本轮输入摘要。 */
    @JsonProperty("customer_message_summary")
    @JsonAlias("customerMessageSummary")
    private String customerMessageSummary;

    /** report_record.answer_status，模型判定本轮回答是否有效。 */
    @JsonProperty("answer_status")
    @JsonAlias("answerStatus")
    private String answerStatus;

    /** report_record.processing_type，模型对本轮回答的处理方式。 */
    @JsonProperty("processing_type")
    @JsonAlias("processingType")
    private String processingType;

    /** report_record.next_action，下一步动作。 */
    @JsonProperty("next_action")
    @JsonAlias("nextAction")
    private String nextAction;

    /** report_record.extracted_information 原始 JSON。 */
    @JsonProperty("extracted_information")
    @JsonAlias("extractedInformation")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String extractedInformation;

    /** report_record.milestone_snapshot 原始 JSON。 */
    @JsonProperty("milestone_snapshot")
    @JsonAlias("milestoneSnapshot")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String milestoneSnapshot;

    /** LLM 输出的本轮报告记录对象，按原始 JSON 保存。 */
    @JsonProperty("report_record")
    @JsonAlias("reportRecord")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String reportRecord;

    /** LLM 输出的完整状态对象，按原始 JSON 保存。 */
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String state;

    /** LLM 输出的推理摘要对象，按原始 JSON 保存。 */
    @JsonProperty("reasoning_summary")
    @JsonAlias("reasoningSummary")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String reasoningSummary;

    /** LLM 输出的动作决策对象，按原始 JSON 保存。 */
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String decision;

    /** report_record.retry_count，本轮重试或澄清次数。 */
    @JsonProperty("retry_count")
    @JsonAlias("retryCount")
    private Integer retryCount;

    /** report_record.skipped，是否跳过本轮记录。 */
    private String skipped;

    /** report_record.skip_reason，跳过原因。 */
    @JsonProperty("skip_reason")
    @JsonAlias("skipReason")
    private String skipReason;

    /** 兼容旧 B 端：咨询问题，Dify 场景下默认取 questionCode。 */
    @JsonProperty("question")
    private String question;

    /** 兼容旧 B 端：客户回答，Dify 场景下默认取 customerMessage。 */
    @JsonProperty("answer")
    private String answer;

    /** 兼容旧 B 端：判定依据，Dify 场景下默认取 reasoningSummary。 */
    @JsonProperty("advice")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String advice;

    /** 兼容旧 B 端：是否通过，Dify 场景下由 answerStatus 归一化为通过/不通过。 */
    @JsonProperty("is_pass")
    @JsonAlias("isPass")
    private String isPass;

    /** 兼容旧 B 端：是否多次回答，Dify 场景下由 retryCount 归一化为是/否。 */
    @JsonProperty("is_second_answer")
    @JsonAlias("isSecondAnswer")
    private String isSecondAnswer;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    @Builder.Default
    private Integer dr = 0;

}
