package com.project.consulation.domain.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.project.consulation.config.JsonTextDeserializer;
import com.project.consulation.domain.entity.ConsulationDetail;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 新增咨询明细接口入参。
 *
 * <p>Dify 会把状态机合并结果、兼容旧报告字段、旧 B 端字段混合传入；
 * DTO 负责完整接收请求体，最终只把 consulation_detail 表真实字段映射到实体入库。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsulationDetailSaveRequest {

    private String consulNo;

    @JsonProperty("conversation_id")
    @JsonAlias("conversationId")
    private String conversationId;

    @JsonProperty("user_id")
    @JsonAlias("userId")
    private String userId;

    @JsonProperty("question_code")
    @JsonAlias("questionCode")
    private String questionCode;

    @JsonProperty("current_q")
    @JsonAlias("currentQ")
    private String currentQ;

    @JsonProperty("turn_no")
    @JsonAlias("turnNo")
    private Integer turnNo;

    @JsonProperty("flow_status")
    @JsonAlias("flowStatus")
    private String flowStatus;

    @JsonProperty("customer_message")
    @JsonAlias("customerMessage")
    private String customerMessage;

    @JsonProperty("customer_reply")
    @JsonAlias("customerReply")
    private String customerReply;

    @JsonProperty("display_reply")
    @JsonAlias("displayReply")
    private String displayReply;

    @JsonProperty("customer_message_summary")
    @JsonAlias("customerMessageSummary")
    private String customerMessageSummary;

    @JsonProperty("answer_status")
    @JsonAlias("answerStatus")
    private String answerStatus;

    @JsonProperty("processing_type")
    @JsonAlias("processingType")
    private String processingType;

    @JsonProperty("next_action")
    @JsonAlias("nextAction")
    private String nextAction;

    @JsonProperty("extracted_information")
    @JsonAlias("extractedInformation")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String extractedInformation;

    @JsonProperty("milestone_snapshot")
    @JsonAlias("milestoneSnapshot")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String milestoneSnapshot;

    @JsonProperty("report_record")
    @JsonAlias("reportRecord")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String reportRecord;

    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String state;

    @JsonProperty("state_json")
    @JsonAlias("stateJson")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String stateJson;

    @JsonProperty("reasoning_summary")
    @JsonAlias("reasoningSummary")
    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String reasoningSummary;

    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String decision;

    @JsonProperty("retry_count")
    @JsonAlias("retryCount")
    private Integer retryCount;

    private String skipped;

    @JsonProperty("skip_reason")
    @JsonAlias("skipReason")
    private String skipReason;

    private String question;

    private String answer;

    @JsonDeserialize(using = JsonTextDeserializer.class)
    private String advice;

    @JsonProperty("is_pass")
    @JsonAlias("isPass")
    private String isPass;

    @JsonProperty("is_second_answer")
    @JsonAlias("isSecondAnswer")
    private String isSecondAnswer;

    private String createTime;

    @Builder.Default
    private Integer dr = 0;

    public ConsulationDetail toEntity() {
        return ConsulationDetail.builder()
                .consulNo(consulNo)
                .conversationId(conversationId)
                .userId(userId)
                .questionCode(questionCode)
                .currentQ(currentQ)
                .turnNo(turnNo)
                .flowStatus(flowStatus)
                .customerMessage(customerMessage)
                .customerReply(customerReply)
                .state(state)
                .reasoningSummary(reasoningSummary)
                .question(question)
                .answer(answer)
                .advice(advice)
                .isPass(isPass)
                .isSecondAnswer(isSecondAnswer)
                .createTime(createTime)
                .dr(dr)
                .build();
    }
}
