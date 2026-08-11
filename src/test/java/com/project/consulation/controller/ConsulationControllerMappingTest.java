package com.project.consulation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.config.GlobalExceptionHandler;
import com.project.consulation.config.UserContext;
import com.project.consulation.domain.dto.ConsulationDetailSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.User;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ConsulationControllerMappingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;

    @Mock
    private ConsulationService consulationService;

    @Mock
    private DifyChatSessionService difyChatSessionService;

    @BeforeEach
    void setUp() {
        ConsulationController controller = new ConsulationController();
        ReflectionTestUtils.setField(controller, "consulationService", consulationService);
        ReflectionTestUtils.setField(controller, "difyChatSessionService", difyChatSessionService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void difySaveLeadTurnIsHandledByConsulationController() throws Exception {
        when(consulationService.insertConsulDetail(any(ConsulationDetailSaveRequest.class))).thenReturn(1);
        String stateJson = "{\"turn_no\":1,\"current_q\":\"Q2\",\"flow_status\":\"active\"}";

        mockMvc.perform(post("/dify/report/save-lead-turn")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(objectMapper.createObjectNode()
                                .put("conversation_id", "conv-001")
                                .put("user_id", "user-001")
                                .put("customer_message", "hello")
                                .put("customer_reply", "请问当前交流主要用于可研阶段，还是项目实施阶段？")
                                .put("reasoning_summary", "Q1核心字段完整，可进入Q2。")
                                .put("state_json", stateJson))))
                .andExpect(status().isOk());

        ArgumentCaptor<ConsulationDetailSaveRequest> captor = ArgumentCaptor.forClass(ConsulationDetailSaveRequest.class);
        verify(consulationService).insertConsulDetail(captor.capture());
        assertEquals("conv-001", captor.getValue().getConversationId());
        assertEquals(stateJson, captor.getValue().getStateJson());
        assertEquals("请问当前交流主要用于可研阶段，还是项目实施阶段？", captor.getValue().getCustomerReply());
        assertEquals("Q1核心字段完整，可进入Q2。", captor.getValue().getReasoningSummary());
    }

    @Test
    void consulAddDetailReturnsBadRequestWhenBodyIsArray() throws Exception {
        mockMvc.perform(post("/consul/add/detail")
                        .contentType("application/json")
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求体 JSON 格式错误，请传入一个 JSON 对象"));
    }

    @Test
    void consulAddAcceptsChatSessionIdInRequestBody() throws Exception {
        when(consulationService.insertConsul(any(Consulation.class))).thenReturn("U9001001");

        mockMvc.perform(post("/consul/add")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(objectMapper.createObjectNode()
                                .put("conversationId", "conv-001")
                                .put("chatSessionId", "chat-session-001"))))
                .andExpect(status().isOk());

        ArgumentCaptor<Consulation> captor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationService).insertConsul(captor.capture());
        assertEquals("conv-001", captor.getValue().getConversationId());
        assertEquals("chat-session-001", captor.getValue().getChatSessionId());
    }

    @Test
    void consulAddReturnsBadRequestWhenChatSessionIdIsInvalid() throws Exception {
        doThrow(new IllegalArgumentException("chatSessionId 无效或已过期"))
                .when(consulationService).insertConsul(any(Consulation.class));

        mockMvc.perform(post("/consul/add")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(objectMapper.createObjectNode()
                                .put("conversationId", "conv-001")
                                .put("chatSessionId", "missing-chat-session"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("chatSessionId 无效或已过期"));
    }

    @Test
    void difySessionCreationReturnsResumeModeForRunningConsulation() throws Exception {
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        UserContext.setUser(user);

        Consulation running = new Consulation();
        running.setId(8);
        running.setConsulNo("U1001001");
        running.setConversationId("conv-001");
        running.setUserCode("U1001");
        running.setConsulStatus(ConsulStatusEnum.RUNNING.getValue());
        running.setCurrentQ("Q4");

        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("chat-session-001");
        when(consulationService.getOne(any(), eq(false))).thenReturn(running);
        when(difyChatSessionService.getActiveSessionForUser(any(User.class))).thenReturn(session);

        mockMvc.perform(post("/dify/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("RESUME"))
                .andExpect(jsonPath("$.data.chatSessionId").value("chat-session-001"))
                .andExpect(jsonPath("$.data.difyUserId").value("U1001_chat-session-001"))
                .andExpect(jsonPath("$.data.conversationId").value("conv-001"))
                .andExpect(jsonPath("$.data.consulNo").value("U1001001"))
                .andExpect(jsonPath("$.data.currentQ").value("Q4"));

        verify(difyChatSessionService).getActiveSessionForUser(user);
        verify(difyChatSessionService, never()).createNewForUser(user);
    }

    @Test
    void difySessionCreationReturnsNewModeWhenLatestConsulationIsDone() throws Exception {
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        UserContext.setUser(user);

        Consulation finished = new Consulation();
        finished.setId(8);
        finished.setConsulNo("U1001001");
        finished.setConversationId("conv-001");
        finished.setUserCode("U1001");
        finished.setConsulStatus(ConsulStatusEnum.FILL_COMPLETE.getValue());
        finished.setCurrentQ("done");

        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("new-chat-session-001");
        when(consulationService.getOne(any(), eq(false))).thenReturn(finished);
        when(difyChatSessionService.createNewForUser(any(User.class))).thenReturn(session);

        mockMvc.perform(post("/dify/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("NEW"))
                .andExpect(jsonPath("$.data.chatSessionId").value("new-chat-session-001"))
                .andExpect(jsonPath("$.data.difyUserId").value("U1001_new-chat-session-001"));

        verify(difyChatSessionService).createNewForUser(user);
    }
}
