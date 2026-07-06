package com.project.consulation.service.impl;

import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.mapper.ConsulNoSeqMapper;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ReliabilityAnalysisMapper;
import com.project.consulation.service.DifyChatSessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsulationServiceImplTest {

    private ConsulationServiceImpl service;

    @Mock
    private ConsulationMapper consulationMapper;

    @Mock
    private ConsulNoSeqMapper consulNoSeqMapper;

    @Mock
    private ConsulationDetailMapper consulationDetailMapper;

    @Mock
    private ReliabilityAnalysisMapper reliabilityAnalysisMapper;

    @Mock
    private DifyChatSessionService difyChatSessionService;

    @BeforeEach
    void setUp() {
        service = new ConsulationServiceImpl();
        ReflectionTestUtils.setField(service, "consulationMapper", consulationMapper);
        ReflectionTestUtils.setField(service, "consulNoSeqMapper", consulNoSeqMapper);
        ReflectionTestUtils.setField(service, "consulationDetailMapper", consulationDetailMapper);
        ReflectionTestUtils.setField(service, "reliabilityAnalysisMapper", reliabilityAnalysisMapper);
        ReflectionTestUtils.setField(service, "difyChatSessionService", difyChatSessionService);
    }

    @Test
    void insertConsulReturnsExistingConsulNoWhenConversationAlreadyExists() {
        Consulation existing = new Consulation();
        existing.setConsulNo("EXIST001");

        when(consulationMapper.selectOne(any())).thenReturn(existing);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");
        request.setUserCode("user-001");

        String consulNo = service.insertConsul(request);

        assertEquals("EXIST001", consulNo);
        verify(consulationMapper, never()).insert(any(Consulation.class));
        verify(consulNoSeqMapper, never()).initSeqIfNotExists(any());
    }

    @Test
    void insertConsulFillsUserSnapshotFromChatSessionId() {
        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("chat-session-001");
        session.setUserId(12);
        session.setUserCode("U9001");
        session.setUserName("李四");
        session.setUserPhone("13900000000");
        session.setUserEmail("lisi@example.com");
        session.setCompanyName("上海示例科技有限公司");

        when(consulationMapper.selectOne(any())).thenReturn(null);
        when(difyChatSessionService.getByChatSessionId("chat-session-001")).thenReturn(session);
        when(consulNoSeqMapper.getSeqValue("U9001")).thenReturn(1);
        when(consulationMapper.insert(any(Consulation.class))).thenReturn(1);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");
        request.setChatSessionId("chat-session-001");
        request.setConsulType("Dify问答");

        String consulNo = service.insertConsul(request);

        ArgumentCaptor<Consulation> captor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).insert(captor.capture());
        Consulation saved = captor.getValue();

        assertEquals("U9001001", consulNo);
        assertEquals("U9001", saved.getUserCode());
        assertEquals("李四", saved.getUserName());
        assertEquals("13900000000", saved.getUserPhone());
        assertEquals("lisi@example.com", saved.getUserEmail());
        assertEquals("上海示例科技有限公司", saved.getCompanyName());
        assertEquals("Dify问答", saved.getConsulType());
        assertEquals(Integer.valueOf(0), saved.getDr());
    }

    @Test
    void insertConsulRejectsInvalidChatSessionIdBeforeCreatingFallbackDifyRecord() {
        lenient().when(consulationMapper.selectOne(any())).thenReturn(null);
        lenient().when(consulNoSeqMapper.getSeqValue("DIFY")).thenReturn(1);
        lenient().when(consulationMapper.insert(any(Consulation.class))).thenReturn(1);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");
        request.setChatSessionId("missing-chat-session");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.insertConsul(request));

        assertTrue(exception.getMessage().contains("chatSessionId"));
        verify(consulationMapper, never()).insert(any(Consulation.class));
        verify(consulNoSeqMapper, never()).initSeqIfNotExists(any());
    }

    @Test
    void insertConsulRejectsDifyRequestWithoutChatSessionAndOwnerSnapshot() {
        lenient().when(consulationMapper.selectOne(any())).thenReturn(null);
        lenient().when(consulNoSeqMapper.getSeqValue("DIFY")).thenReturn(1);
        lenient().when(consulationMapper.insert(any(Consulation.class))).thenReturn(1);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.insertConsul(request));

        assertTrue(exception.getMessage().contains("chatSessionId"));
        verify(consulationMapper, never()).insert(any(Consulation.class));
        verify(consulNoSeqMapper, never()).initSeqIfNotExists(any());
    }

    @Test
    void generateConsulNoDoesNotPadShortUserCodeWithSpaces() {
        when(consulNoSeqMapper.getSeqValue("1")).thenReturn(1);

        String consulNo = service.generateConsulNo("1");

        assertEquals("1001", consulNo);
    }

    @Test
    void insertConsulDetailFillsDifyFieldsAndResolvesConsulNoByConversationId() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetail detail = ConsulationDetail.builder()
                .consulNo("1")
                .conversationId("conv-001")
                .userId("user-001")
                .customerMessage("投资计划已经落实了")
                .reportRecord("{\"question_code\":\"Q3\",\"turn_no\":4,\"answer_status\":\"有效\","
                        + "\"processing_type\":\"通过记录\",\"next_action\":\"进入Q4投产节点\","
                        + "\"customer_message_summary\":\"客户补充说明投资计划已经落实。\","
                        + "\"extracted_information\":{\"items\":[{\"key\":\"investment_plan_time\",\"value\":\"2026年1月已确定并已落实\"}]},"
                        + "\"milestone_snapshot\":{\"investment_time\":\"2026年1月已确定并已落实\"},"
                        + "\"reasoning_summary\":{\"basis\":\"客户明确说明投资计划已经落实\"},"
                        + "\"retry_count\":0,\"skipped\":\"否\",\"skip_reason\":\"\"}")
                .state("{\"current_q\":\"Q4\",\"flow_status\":\"active\",\"turn_no\":4}")
                .decision("{\"next_action\":\"进入Q4投产节点\"}")
                .build();

        int result = service.insertConsulDetail(detail);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();
        assertEquals(1, result);
        assertEquals("REAL001", saved.getConsulNo());
        assertEquals("Q3", saved.getQuestionCode());
        assertEquals("Q4", saved.getCurrentQ());
        assertEquals(Integer.valueOf(4), saved.getTurnNo());
        assertEquals("active", saved.getFlowStatus());
        assertEquals("有效", saved.getAnswerStatus());
        assertEquals("通过记录", saved.getProcessingType());
        assertEquals("进入Q4投产节点", saved.getNextAction());
        assertEquals("客户补充说明投资计划已经落实。", saved.getCustomerMessageSummary());
        assertEquals("通过", saved.getIsPass());
        assertEquals("否", saved.getIsSecondAnswer());
        assertEquals("Q3", saved.getQuestion());
        assertEquals("投资计划已经落实了", saved.getAnswer());
        assertEquals(0, saved.getDr());
    }
}
