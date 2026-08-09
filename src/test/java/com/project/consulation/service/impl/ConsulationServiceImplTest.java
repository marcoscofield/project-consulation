package com.project.consulation.service.impl;

import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.enums.ConsulTypeEnum;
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
    void insertConsulDefaultsConsulTypeToEnumTypeOne() {
        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("chat-session-001");
        session.setUserCode("U9001");
        session.setUserName("李四");
        session.setCompanyName("上海示例科技有限公司");

        when(consulationMapper.selectOne(any())).thenReturn(null);
        when(difyChatSessionService.getByChatSessionId("chat-session-001")).thenReturn(session);
        when(consulNoSeqMapper.getSeqValue("U9001")).thenReturn(1);
        when(consulationMapper.insert(any(Consulation.class))).thenReturn(1);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");
        request.setChatSessionId("chat-session-001");

        service.insertConsul(request);

        ArgumentCaptor<Consulation> captor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).insert(captor.capture());
        assertEquals(ConsulTypeEnum.CONSUL_NEED_PURCHASE_EQUIPMENT.getValue(), captor.getValue().getConsulType());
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

    @Test
    void insertConsulDetailNormalizesLegacyBusinessUserIdWithConsulationUserCode() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setUserCode("U9001");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetail detail = ConsulationDetail.builder()
                .conversationId("conv-001")
                .userId("business_user_2_3e6650de9b6146b1974e49feb98d1028")
                .reportRecord("{\"question_code\":\"Q2\"}")
                .build();

        service.insertConsulDetail(detail);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        assertEquals("U9001_3e6650de9b6146b1974e49feb98d1028", detailCaptor.getValue().getUserId());
    }

    @Test
    void insertConsulDetailMarksConsulationCompleteWhenCurrentQIsDone() {
        Consulation existing = new Consulation();
        existing.setId(16);
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setConsulStatus(ConsulStatusEnum.RUNNING.getValue());
        existing.setConsulTime("2026-07-07 10:00:00");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(consulationMapper.updateById(any(Consulation.class))).thenReturn(1);

        ConsulationDetail detail = ConsulationDetail.builder()
                .conversationId("conv-001")
                .customerMessage("已经全部确认")
                .customerReply("本次问答已完成")
                .state("{\"current_q\":\"done\",\"flow_status\":\"finished\",\"turn_no\":8}")
                .build();

        int result = service.insertConsulDetail(detail);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).updateById(consulationCaptor.capture());
        Consulation updated = consulationCaptor.getValue();

        assertEquals(1, result);
        assertEquals("REAL001", detail.getConsulNo());
        assertEquals("done", updated.getCurrentQ());
        assertEquals("finished", updated.getFlowStatus());
        assertEquals(Integer.valueOf(8), updated.getTurnNo());
        assertEquals("已经全部确认", updated.getLastCustomerMessage());
        assertEquals("本次问答已完成", updated.getLastCustomerReply());
        assertEquals(ConsulStatusEnum.FILL_COMPLETE.getValue(), updated.getConsulStatus());
    }

    @Test
    void insertConsulDetailUpdatesConsulationProjectSnapshotAfterQuestionOne() {
        Consulation existing = new Consulation();
        existing.setId(16);
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setConsulStatus(ConsulStatusEnum.RUNNING.getValue());
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(consulationMapper.updateById(any(Consulation.class))).thenReturn(1);

        ConsulationDetail detail = ConsulationDetail.builder()
                .conversationId("conv-001")
                .customerMessage("公司是北京滴普科技股份有限公司，项目是一体化工业加工项目，地点成都")
                .customerReply("收到，已记录项目基本信息")
                .reportRecord("{\"question_code\":\"Q1\",\"turn_no\":1,\"answer_status\":\"有效\","
                        + "\"extracted_information\":{\"items\":["
                        + "{\"key\":\"company_name\",\"value\":\"北京滴普科技股份有限公司\"},"
                        + "{\"key\":\"project_name\",\"value\":\"一体化工业加工项目\"},"
                        + "{\"key\":\"project_location\",\"value\":\"成都\"}]},"
                        + "\"milestone_snapshot\":{\"project_stage\":\"\"}}")
                .state("{\"current_q\":\"Q2\",\"flow_status\":\"active\",\"turn_no\":1,"
                        + "\"confirmed_information\":{\"company_name\":\"北京滴普科技股份有限公司\","
                        + "\"project_name\":\"一体化工业加工项目\",\"project_location\":\"成都\",\"project_stage\":\"可研阶段\"},"
                        + "\"milestones\":{\"project_stage\":\"可研阶段\"}}")
                .build();

        int result = service.insertConsulDetail(detail);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).updateById(consulationCaptor.capture());
        Consulation updated = consulationCaptor.getValue();

        assertEquals(1, result);
        assertEquals("REAL001", detail.getConsulNo());
        assertEquals("北京滴普科技股份有限公司", updated.getCompanyName());
        assertEquals("一体化工业加工项目", updated.getProjectName());
        assertEquals("成都", updated.getProjectLocation());
        assertEquals("可研阶段", updated.getProjectStage());
        assertEquals("Q2", updated.getCurrentQ());
        assertEquals("active", updated.getFlowStatus());
        assertEquals(Integer.valueOf(1), updated.getTurnNo());
        assertEquals("公司是北京滴普科技股份有限公司，项目是一体化工业加工项目，地点成都", updated.getLastCustomerMessage());
        assertEquals("收到，已记录项目基本信息", updated.getLastCustomerReply());
        assertTrue(updated.getConfirmedInformation().contains("\"project_name\":\"一体化工业加工项目\""));
        assertTrue(updated.getMilestones().contains("\"project_stage\":\"可研阶段\""));
    }
}
