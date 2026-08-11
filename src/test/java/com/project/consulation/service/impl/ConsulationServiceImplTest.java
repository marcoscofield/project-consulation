package com.project.consulation.service.impl;

import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ConsulationQuestion;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.dto.ConsulationDetailSaveRequest;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.enums.ConsulTypeEnum;
import com.project.consulation.mapper.ConsulNoSeqMapper;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ConsulationQuestionMapper;
import com.project.consulation.mapper.ReliabilityAnalysisMapper;
import com.project.consulation.service.DifyChatSessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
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
    private ConsulationQuestionMapper consulationQuestionMapper;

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
        ReflectionTestUtils.setField(service, "consulationQuestionMapper", consulationQuestionMapper);
        ReflectionTestUtils.setField(service, "reliabilityAnalysisMapper", reliabilityAnalysisMapper);
        ReflectionTestUtils.setField(service, "difyChatSessionService", difyChatSessionService);
    }

    private static String todaySeqDate() {
        return LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private static String expectedConsulNo(int seq) {
        return String.format("C%s%06d", todaySeqDate(), seq);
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
        when(consulNoSeqMapper.getSeqValue(any())).thenReturn(1);
        when(consulationMapper.insert(any(Consulation.class))).thenReturn(1);

        Consulation request = new Consulation();
        request.setConversationId("conv-001");
        request.setChatSessionId("chat-session-001");
        request.setConsulType("Dify问答");

        String consulNo = service.insertConsul(request);

        ArgumentCaptor<Consulation> captor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).insert(captor.capture());
        Consulation saved = captor.getValue();

        assertEquals(expectedConsulNo(1), consulNo);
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
        when(consulNoSeqMapper.getSeqValue(any())).thenReturn(1);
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
    void generateConsulNoUsesDatePrefixAndSixDigitDailySequence() {
        String today = todaySeqDate();
        when(consulNoSeqMapper.getSeqValue(any())).thenReturn(1);

        String consulNo = service.generateConsulNo("1");

        assertEquals(expectedConsulNo(1), consulNo);
        verify(consulNoSeqMapper).initSeqIfNotExists(today);
        verify(consulNoSeqMapper).incrementSeq(today);
        verify(consulNoSeqMapper).getSeqValue(today);
    }

    @Test
    void insertConsulDetailFillsDifyFieldsAndResolvesConsulNoByConversationId() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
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

        int result = service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();
        assertEquals(1, result);
        assertEquals("REAL001", saved.getConsulNo());
        assertEquals("Q3", saved.getQuestionCode());
        assertEquals("Q4", saved.getCurrentQ());
        assertEquals(Integer.valueOf(4), saved.getTurnNo());
        assertEquals("active", saved.getFlowStatus());
        assertTrue(saved.getReasoningSummary().contains("客户明确说明投资计划已经落实"));
        assertEquals("想了解一下，购买我司设备所需要的资金来源大约何时可以落实？", saved.getQuestion());
        assertEquals("通过", saved.getIsPass());
        assertEquals("否", saved.getIsSecondAnswer());
        assertEquals("投资计划已经落实了", saved.getAnswer());
        assertEquals(0, saved.getDr());
    }

    @Test
    void insertConsulDetailUsesPreviousCurrentQuestionWhenStateOnlyContainsNextQuestion() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setCurrentQ("Q1");
        existing.setFlowStatus("active");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .customerMessage("北京滴普科技股份有限公司，一体化工业加工项目，成都")
                .reportRecord("/")
                .state("{\"current_q\":\"Q2\",\"flow_status\":\"active\",\"turn_no\":1}")
                .reasoningSummary("{\"basis\":\"客户已提供 Q1 所需基本信息\"}")
                .build();

        service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();
        assertEquals("Q1", saved.getQuestionCode());
        assertEquals("Q2", saved.getCurrentQ());
        assertEquals("北京滴普科技股份有限公司，一体化工业加工项目，成都", saved.getAnswer());
    }

    @Test
    void insertConsulDetailUsesStateMachineMergeResultPayload() {
        Consulation existing = new Consulation();
        existing.setId(16);
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setCurrentQ("Q1");
        existing.setFlowStatus("active");
        existing.setConsulStatus(ConsulStatusEnum.RUNNING.getValue());
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(consulationMapper.updateById(any(Consulation.class))).thenReturn(1);

        String stateJson = "{\"schema_version\":\"2026-08-03-v6\",\"initialized\":true,"
                + "\"turn_no\":1,\"current_q\":\"Q2\",\"no_progress_streak\":0,"
                + "\"last_turn_signal\":\"progress\",\"flow_status\":\"active\","
                + "\"confirmed_information\":{\"company_name\":\"北京滴普科技股份有限公司\","
                + "\"project_name\":\"滴普化工\",\"project_location\":\"成都\"},"
                + "\"missing_information\":[],\"milestones\":{},\"pending_clarification\":{\"type\":\"none\"}}";
        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .userId("user-001")
                .customerMessage("公司名称：北京滴普科技股份有限公司，项目名称：滴普化工，项目所在地：成都")
                .customerReply("请问当前交流主要用于可研阶段，还是项目实施阶段？")
                .reasoningSummary("客户提供了可识别的公司名称、项目名称及项目所在地；字段准入及全局关系校验均无异常，Q1核心字段完整，可进入Q2。")
                .stateJson(stateJson)
                .build();

        int result = service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();
        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).updateById(consulationCaptor.capture());
        Consulation updated = consulationCaptor.getValue();

        assertEquals(1, result);
        assertEquals("REAL001", saved.getConsulNo());
        assertEquals("Q1", saved.getQuestionCode());
        assertEquals("Q2", saved.getCurrentQ());
        assertEquals(Integer.valueOf(1), saved.getTurnNo());
        assertEquals("active", saved.getFlowStatus());
        assertEquals(stateJson, saved.getState());
        assertEquals("请问当前交流主要用于可研阶段，还是项目实施阶段？", saved.getCustomerReply());
        assertEquals("通过", saved.getIsPass());
        assertEquals("否", saved.getIsSecondAnswer());
        assertEquals("公司名称：北京滴普科技股份有限公司，项目名称：滴普化工，项目所在地：成都", saved.getAnswer());
        assertEquals("客户提供了可识别的公司名称、项目名称及项目所在地；字段准入及全局关系校验均无异常，Q1核心字段完整，可进入Q2。",
                saved.getAdvice());
        assertEquals("北京滴普科技股份有限公司", updated.getCompanyName());
        assertEquals("滴普化工", updated.getProjectName());
        assertEquals("成都", updated.getProjectLocation());
        assertEquals("Q2", updated.getCurrentQ());
        assertEquals("active", updated.getFlowStatus());
        assertEquals(Integer.valueOf(1), updated.getTurnNo());
        assertEquals(saved.getCustomerMessage(), updated.getLastCustomerMessage());
        assertEquals(saved.getCustomerReply(), updated.getLastCustomerReply());
        assertTrue(updated.getConfirmedInformation().contains("\"project_name\":\"滴普化工\""));
    }

    @Test
    void insertConsulDetailPersistsCustomerMessageAndAnswerFromRequest() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setCurrentQ("Q1");
        existing.setFlowStatus("active");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .customerMessage("公司是北京滴普科技股份有限公司，项目是一体化工业加工项目，地点成都")
                .customerReply("请问当前交流主要用于可研阶段，还是项目实施阶段？")
                .stateJson("{\"current_q\":\"Q2\",\"flow_status\":\"active\",\"turn_no\":1}")
                .reasoningSummary("Q1三个核心字段均已提供且具备可识别性，可进入Q2。")
                .build();

        service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();

        assertEquals("公司是北京滴普科技股份有限公司，项目是一体化工业加工项目，地点成都", saved.getCustomerMessage());
        assertEquals("公司是北京滴普科技股份有限公司，项目是一体化工业加工项目，地点成都", saved.getAnswer());
    }

    @Test
    void insertConsulDetailRejectsMissingCustomerMessageAndAnswer() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setCurrentQ("Q1");
        existing.setFlowStatus("active");
        when(consulationMapper.selectOne(any())).thenReturn(existing);

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .customerReply("请问当前交流主要用于可研阶段，还是项目实施阶段？")
                .stateJson("{\"current_q\":\"Q2\",\"flow_status\":\"active\",\"turn_no\":1}")
                .reasoningSummary("Q1三个核心字段均已提供且具备可识别性，可进入Q2。")
                .build();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.insertConsulDetail(request));

        assertTrue(exception.getMessage().contains("customer_message"));
        verify(consulationDetailMapper, never()).insert(any(ConsulationDetail.class));
    }

    @Test
    void insertConsulDetailPrefersMergedStateJsonWhenRawStateAlsoExists() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setConversationId("conv-001");
        existing.setCurrentQ("Q1");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        String rawState = "{\"current_q\":\"Q9\",\"flow_status\":\"raw\",\"turn_no\":99}";
        String mergedStateJson = "{\"current_q\":\"Q2\",\"flow_status\":\"active\",\"turn_no\":1,"
                + "\"confirmed_information\":{\"company_name\":\"北京滴普科技股份有限公司\"}}";
        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .customerMessage("北京滴普科技股份有限公司，滴普化工，成都")
                .state(rawState)
                .stateJson(mergedStateJson)
                .build();

        service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();

        assertEquals(mergedStateJson, saved.getState());
        assertEquals("Q2", saved.getCurrentQ());
        assertEquals(Integer.valueOf(1), saved.getTurnNo());
        assertEquals("active", saved.getFlowStatus());
    }

    @Test
    void getConsulDetailDisplaysQuestionTextFromDictionary() {
        Consulation consulation = new Consulation();
        consulation.setConsulNo("REAL001");
        when(consulationMapper.selectOne(any())).thenReturn(consulation);
        when(consulationDetailMapper.getIsPassCount("REAL001", "通过")).thenReturn(1);
        when(consulationDetailMapper.getIsPassCount("REAL001", "不通过")).thenReturn(0);
        when(consulationDetailMapper.getIsSecondAnswerCount("REAL001")).thenReturn(0);
        when(reliabilityAnalysisMapper.selectOne(any())).thenReturn(null);

        ConsulationDetail detail = ConsulationDetail.builder()
                .id(1)
                .consulNo("REAL001")
                .question("llm.structured_output.state.current_q")
                .questionCode("Q1")
                .answer("北京滴普科技股份有限公司，一体化工业加工项目，成都")
                .isPass("通过")
                .isSecondAnswer("否")
                .build();
        when(consulationDetailMapper.selectList(any())).thenReturn(Arrays.asList(detail));
        ConsulationQuestion question = new ConsulationQuestion();
        question.setQuestionCode("Q1");
        question.setQuestionText("字典表里的 Q1 问题文案");
        when(consulationQuestionMapper.selectList(any())).thenReturn(Arrays.asList(question));

        Map<String, Object> response = service.getConsulDetail("REAL001");
        List<Map<String, Object>> detailInfo = (List<Map<String, Object>>) response.get("detailInfo");

        assertEquals(1, detailInfo.size());
        assertEquals("字典表里的 Q1 问题文案", detailInfo.get(0).get("question"));
    }

    @Test
    void insertConsulDetailNormalizesLegacyBusinessUserIdWithConsulationUserCode() {
        Consulation existing = new Consulation();
        existing.setConsulNo("REAL001");
        existing.setUserCode("U9001");
        when(consulationMapper.selectOne(any())).thenReturn(existing);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .userId("business_user_2_3e6650de9b6146b1974e49feb98d1028")
                .reportRecord("{\"question_code\":\"Q2\"}")
                .answer("当前交流用于可研阶段")
                .build();

        service.insertConsulDetail(request);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();
        assertEquals("U9001_3e6650de9b6146b1974e49feb98d1028", saved.getUserId());
        assertEquals("当前交流用于可研阶段", saved.getCustomerMessage());
        assertEquals("当前交流用于可研阶段", saved.getAnswer());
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

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
                .conversationId("conv-001")
                .customerMessage("已经全部确认")
                .customerReply("本次问答已完成")
                .state("{\"current_q\":\"done\",\"flow_status\":\"finished\",\"turn_no\":8}")
                .build();

        int result = service.insertConsulDetail(request);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper, times(2)).updateById(consulationCaptor.capture());
        List<Consulation> updatedRecords = consulationCaptor.getAllValues();
        Consulation updated = updatedRecords.get(updatedRecords.size() - 1);
        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();

        assertEquals(1, result);
        assertEquals("REAL001", saved.getConsulNo());
        assertEquals(2, updatedRecords.size());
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

        ConsulationDetailSaveRequest request = ConsulationDetailSaveRequest.builder()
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

        int result = service.insertConsulDetail(request);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationMapper).updateById(consulationCaptor.capture());
        Consulation updated = consulationCaptor.getValue();
        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail saved = detailCaptor.getValue();

        assertEquals(1, result);
        assertEquals("REAL001", saved.getConsulNo());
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
