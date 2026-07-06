package com.project.consulation.domain.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

/**
 * Dify 工作流保存每轮问答报告的请求体。
 */
@Data
public class DifyReportSaveRequest {

    /** Dify 系统会话 ID，对应 sys.conversation_id。 */
    @JsonProperty("conversation_id")
    private String conversationId;

    /** Dify 系统用户 ID，对应 sys.user_id。 */
    @JsonProperty("user_id")
    private String userId;

    /** 业务系统生成并透传给 Dify 的不透明聊天会话 ID。 */
    @JsonProperty("chat_session_id")
    @JsonAlias("chatSessionId")
    private String chatSessionId;

    /** 进入 Dify 时由业务系统透传的用户编号，优先用于生成 consulNo。 */
    @JsonProperty("user_code")
    private String userCode;

    /** 进入 Dify 时由业务系统透传的用户姓名。 */
    @JsonProperty("user_name")
    private String userName;

    /** 进入 Dify 时由业务系统透传的用户手机号。 */
    @JsonProperty("user_phone")
    private String userPhone;

    /** 进入 Dify 时由业务系统透传的用户邮箱。 */
    @JsonProperty("user_email")
    private String userEmail;

    /** 进入 Dify 时由业务系统透传的咨询类型。 */
    @JsonProperty("consul_type")
    private String consulType;

    /** 进入 Dify 时由业务系统透传的公司名称，模型未抽取到公司时作为兜底。 */
    @JsonProperty("company_name")
    private String companyName;

    /** 客户本轮输入内容。 */
    @JsonProperty("customer_message")
    private String customerMessage;

    /** LLM 面向客户的回复内容。 */
    @JsonProperty("customer_reply")
    private String customerReply;

    /** LLM 最终展示给客户的回复内容。 */
    @JsonProperty("display_reply")
    private String displayReply;

    /** LLM 输出的本轮报告记录对象，按原始 JSON 保存。 */
    @JsonProperty("report_record")
    private JsonNode reportRecord;

    /** LLM 输出的完整状态对象，按原始 JSON 保存。 */
    private JsonNode state;

    /** LLM 输出的推理摘要对象，按原始 JSON 保存。 */
    @JsonProperty("reasoning_summary")
    private JsonNode reasoningSummary;

    /** LLM 输出的动作决策对象，按原始 JSON 保存。 */
    private JsonNode decision;

    /** 当前工作流状态，冗余保存便于后台筛选。 */
    @JsonProperty("flow_status")
    private String flowStatus;

    /** 当前问题编号，冗余保存便于后台筛选。 */
    @JsonProperty("current_q")
    private String currentQ;
}
