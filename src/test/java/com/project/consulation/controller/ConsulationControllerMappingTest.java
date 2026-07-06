package com.project.consulation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.config.GlobalExceptionHandler;
import com.project.consulation.config.UserContext;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.DifyReport;
import com.project.consulation.domain.entity.User;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.service.DifyReportService;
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
import static org.mockito.Mockito.doThrow;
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
    private DifyReportService difyReportService;

    @Mock
    private DifyChatSessionService difyChatSessionService;

    @BeforeEach
    void setUp() {
        ConsulationController controller = new ConsulationController();
        ReflectionTestUtils.setField(controller, "consulationService", consulationService);
        ReflectionTestUtils.setField(controller, "difyReportService", difyReportService);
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
        DifyReport report = new DifyReport();
        report.setId(1L);
        report.setConversationId("conv-001");
        report.setConsulNo("DIFY001");
        when(difyReportService.saveTurn(any())).thenReturn(report);

        mockMvc.perform(post("/dify/report/save-lead-turn")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(objectMapper.createObjectNode()
                                .put("conversation_id", "conv-001")
                                .put("user_id", "user-001")
                                .put("customer_message", "hello")
                                .put("flow_status", "collecting")
                                .put("current_q", "Q1"))))
                .andExpect(status().isOk());

        verify(difyReportService).saveTurn(any());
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
    void difySessionCreationReturnsChatSessionIdForCurrentUser() throws Exception {
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        UserContext.setUser(user);

        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("chat-session-001");
        when(difyChatSessionService.createForUser(any(User.class))).thenReturn(session);

        mockMvc.perform(post("/dify/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chatSessionId").value("chat-session-001"));

        verify(difyChatSessionService).createForUser(user);
    }
}
