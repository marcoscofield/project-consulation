package com.project.consulation.domain.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsulationDetailJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void acceptsDifyObjectFieldsAndStoresThemAsJsonText() throws Exception {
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

        ConsulationDetail detail = objectMapper.readValue(requestBody, ConsulationDetail.class);

        assertEquals("1", detail.getConsulNo());
        assertEquals("d0a8db2c-e43e-4b7b-9149-63cb55f212f6", detail.getConversationId());
        assertTrue(detail.getReportRecord().contains("\"question_code\":\"Q3\""));
        assertTrue(detail.getState().contains("\"current_q\":\"Q4\""));
        assertTrue(detail.getReasoningSummary().contains("投资计划已经落实"));
        assertTrue(detail.getDecision().contains("\"next_action\":\"进入Q4投产节点\""));
    }

    @Test
    void keepsCompatibilityWithLegacyCamelCasePassFields() throws Exception {
        String requestBody = "{"
                + "\"consulNo\":\"C20250911000001\","
                + "\"question\":\"项目阶段\","
                + "\"answer\":\"可研阶段\","
                + "\"isPass\":\"通过\","
                + "\"isSecondAnswer\":\"是\""
                + "}";

        ConsulationDetail detail = objectMapper.readValue(requestBody, ConsulationDetail.class);

        assertEquals("通过", detail.getIsPass());
        assertEquals("是", detail.getIsSecondAnswer());
    }
}
