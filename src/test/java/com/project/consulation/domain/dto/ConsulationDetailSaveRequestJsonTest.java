package com.project.consulation.domain.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.domain.entity.ConsulationDetail;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsulationDetailSaveRequestJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void acceptsDifyObjectFieldsAndStoresThemAsJsonTextOnRequestDto() throws Exception {
        String requestBody = "{"
                + "\"consulNo\":1,"
                + "\"conversation_id\":\"d0a8db2c-e43e-4b7b-9149-63cb55f212f6\","
                + "\"user_id\":\"07ee2073-62c7-49ed-a60a-b13fddf0b022\","
                + "\"customer_message\":\"投资计划已经落实了\","
                + "\"report_record\":{\"question_code\":\"Q3\",\"turn_no\":4,\"answer_status\":\"有效\","
                + "\"extracted_information\":{\"items\":[{\"key\":\"investment_plan_time\",\"value\":\"2026年1月已确定并已落实\"}]},"
                + "\"milestone_snapshot\":{\"investment_time\":\"2026年1月已确定并已落实\"}},"
                + "\"state\":{\"current_q\":\"Q4\",\"flow_status\":\"active\",\"turn_no\":4},"
                + "\"reasoning_summary\":{\"basis\":\"客户明确说明投资计划已经落实\"},"
                + "\"decision\":{\"next_action\":\"进入Q4投产节点\"},"
                + "\"flow_status\":\"active\","
                + "\"current_q\":\"Q4\""
                + "}";

        ConsulationDetailSaveRequest request = objectMapper.readValue(requestBody, ConsulationDetailSaveRequest.class);

        assertEquals("1", request.getConsulNo());
        assertEquals("d0a8db2c-e43e-4b7b-9149-63cb55f212f6", request.getConversationId());
        assertTrue(request.getReportRecord().contains("\"question_code\":\"Q3\""));
        assertTrue(request.getState().contains("\"current_q\":\"Q4\""));
        assertTrue(request.getReasoningSummary().contains("投资计划已经落实"));
        assertTrue(request.getDecision().contains("\"next_action\":\"进入Q4投产节点\""));
    }

    @Test
    void requestDtoKeepsCompatibilityWithLegacyCamelCasePassFields() throws Exception {
        String requestBody = "{"
                + "\"consulNo\":\"C20250911000001\","
                + "\"question\":\"项目阶段\","
                + "\"answer\":\"可研阶段\","
                + "\"isPass\":\"通过\","
                + "\"isSecondAnswer\":\"是\""
                + "}";

        ConsulationDetailSaveRequest request = objectMapper.readValue(requestBody, ConsulationDetailSaveRequest.class);

        assertEquals("通过", request.getIsPass());
        assertEquals("是", request.getIsSecondAnswer());
    }

    @Test
    void requestDtoAcceptsStateMachineMergeResultPayload() throws Exception {
        String stateJson = "{\"schema_version\":\"2026-08-03-v6\",\"initialized\":true,"
                + "\"turn_no\":1,\"current_q\":\"Q2\",\"no_progress_streak\":0,"
                + "\"last_turn_signal\":\"progress\",\"flow_status\":\"active\","
                + "\"confirmed_information\":{\"company_name\":\"北京滴普科技股份有限公司\","
                + "\"project_name\":\"滴普化工\",\"project_location\":\"成都\"},"
                + "\"missing_information\":[],\"milestones\":{},\"pending_clarification\":{\"type\":\"none\"}}";
        String requestBody = "{"
                + "\"consulNo\":\"REAL001\","
                + "\"conversation_id\":\"conv-001\","
                + "\"user_id\":\"user-001\","
                + "\"customer_message\":\"公司名称：北京滴普科技股份有限公司，项目名称：滴普化工，项目所在地：成都\","
                + "\"customer_reply\":\"请问当前交流主要用于可研阶段，还是项目实施阶段？\","
                + "\"reasoning_summary\":\"客户提供了可识别的公司名称、项目名称及项目所在地；字段准入及全局关系校验均无异常，Q1核心字段完整，可进入Q2。\","
                + "\"state_json\":\"" + stateJson.replace("\"", "\\\"") + "\""
                + "}";

        ConsulationDetailSaveRequest request = objectMapper.readValue(requestBody, ConsulationDetailSaveRequest.class);

        assertEquals("REAL001", request.getConsulNo());
        assertEquals("conv-001", request.getConversationId());
        assertEquals("user-001", request.getUserId());
        assertEquals(stateJson, request.getStateJson());
        assertEquals("请问当前交流主要用于可研阶段，还是项目实施阶段？", request.getCustomerReply());
        assertEquals("客户提供了可识别的公司名称、项目名称及项目所在地；字段准入及全局关系校验均无异常，Q1核心字段完整，可进入Q2。",
                request.getReasoningSummary());
    }

    @Test
    void entityOnlyContainsDatabaseFieldsAndNoRequestOnlyTransientFields() {
        Set<String> requestOnlyFields = new HashSet<>(Arrays.asList(
                "displayReply", "customerMessageSummary", "answerStatus", "processingType",
                "nextAction", "extractedInformation", "milestoneSnapshot", "reportRecord",
                "stateJson", "decision", "retryCount", "skipped", "skipReason"
        ));

        for (Field field : ConsulationDetail.class.getDeclaredFields()) {
            assertFalse(requestOnlyFields.contains(field.getName()),
                    "ConsulationDetail 只应保留 consulation_detail 表字段，临时入参字段应放到 ConsulationDetailSaveRequest: "
                            + field.getName());
            TableField tableField = field.getAnnotation(TableField.class);
            assertTrue(tableField == null || tableField.exist(),
                    "ConsulationDetail 不应再通过 @TableField(exist = false) 兼容接口入参: "
                            + field.getName());
        }
    }
}
