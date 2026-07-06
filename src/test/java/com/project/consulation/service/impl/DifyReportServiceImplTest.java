package com.project.consulation.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.project.consulation.domain.dto.DifyReportSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.DifyReport;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.DifyReportMapper;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DifyReportServiceImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private DifyReportMapper difyReportMapper;

    @Mock
    private ConsulationService consulationService;

    @Mock
    private ConsulationDetailMapper consulationDetailMapper;

    @Mock
    private DifyChatSessionService difyChatSessionService;

    @Test
    void saveTurnCreatesConsulationFromManualUserInfoAndModelOutputWhenConversationDoesNotExist() {
        DifyReportServiceImpl service = new DifyReportServiceImpl(
                difyReportMapper, consulationService, consulationDetailMapper, difyChatSessionService, objectMapper);
        DifyReportSaveRequest request = buildRequest();

        when(consulationService.getOne(any(), eq(false))).thenReturn(null);
        when(consulationService.insertConsul(any(Consulation.class))).thenReturn("DIFY001");
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(difyReportMapper.insert(any(DifyReport.class))).thenAnswer(invocation -> {
            DifyReport report = invocation.getArgument(0);
            report.setId(88L);
            return 1;
        });

        DifyReport saved = service.saveTurn(request);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationService).insertConsul(consulationCaptor.capture());
        Consulation consulation = consulationCaptor.getValue();

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        ConsulationDetail detail = detailCaptor.getValue();

        ArgumentCaptor<DifyReport> reportCaptor = ArgumentCaptor.forClass(DifyReport.class);
        verify(difyReportMapper).insert(reportCaptor.capture());
        DifyReport entity = reportCaptor.getValue();

        assertEquals(88L, saved.getId());
        assertEquals("conv-001", consulation.getConversationId());
        assertEquals("U1001", consulation.getUserCode());
        assertEquals("张三", consulation.getUserName());
        assertEquals("13800000000", consulation.getUserPhone());
        assertEquals("zhangsan@example.com", consulation.getUserEmail());
        assertEquals("北京滴普科技股份有限公司", consulation.getCompanyName());
        assertEquals("一体化工业加工项目", consulation.getProjectName());
        assertEquals("成都", consulation.getProjectLocation());
        assertEquals("active", consulation.getFlowStatus());
        assertEquals("Q2", consulation.getCurrentQ());
        assertEquals(Integer.valueOf(1), consulation.getTurnNo());
        assertEquals("项目基本信息：北京滴普科技股份有限公司，一体化工业加工项目，成都", consulation.getLastCustomerMessage());
        assertEquals("收到，已记录贵司项目基本信息。请问当前交流主要用于可研阶段，还是项目实施阶段？", consulation.getLastCustomerReply());
        assertTrue(consulation.getConfirmedInformation().contains("\"project_name\":\"一体化工业加工项目\""));
        assertTrue(consulation.getMilestones().contains("\"arrival_time\":\"\""));
        assertEquals("Dify问答", consulation.getConsulType());

        assertEquals("DIFY001", detail.getConsulNo());
        assertEquals("conv-001", detail.getConversationId());
        assertEquals("dify-user-001", detail.getUserId());
        assertEquals("Q1", detail.getQuestionCode());
        assertEquals("Q2", detail.getCurrentQ());
        assertEquals(Integer.valueOf(1), detail.getTurnNo());
        assertEquals("有效", detail.getAnswerStatus());
        assertEquals("通过记录", detail.getProcessingType());
        assertEquals("进入Q2", detail.getNextAction());
        assertEquals("客户提供公司名称为北京滴普科技股份有限公司，项目名称为一体化工业加工项目，项目所在地为成都。", detail.getCustomerMessageSummary());
        assertEquals("项目基本信息：北京滴普科技股份有限公司，一体化工业加工项目，成都", detail.getCustomerMessage());
        assertEquals("收到，已记录贵司项目基本信息。请问当前交流主要用于可研阶段，还是项目实施阶段？", detail.getCustomerReply());
        assertTrue(detail.getExtractedInformation().contains("\"key\":\"company_name\""));
        assertTrue(detail.getMilestoneSnapshot().contains("\"arrival_time\":\"\""));
        assertTrue(detail.getReportRecord().contains("\"question_code\":\"Q1\""));
        assertTrue(detail.getState().contains("\"flow_status\":\"active\""));
        assertTrue(detail.getReasoningSummary().contains("客户回复覆盖Q1核心字段"));
        assertTrue(detail.getDecision().contains("\"intent\":\"提交项目基本信息\""));
        assertEquals("Q1", detail.getQuestion());
        assertEquals("项目基本信息：北京滴普科技股份有限公司，一体化工业加工项目，成都", detail.getAnswer());
        assertTrue(detail.getAdvice().contains("客户回复覆盖Q1核心字段"));
        assertEquals("通过", detail.getIsPass());
        assertEquals("否", detail.getIsSecondAnswer());
        assertEquals(0, detail.getDr());

        assertEquals("DIFY001", entity.getConsulNo());
        assertEquals("conv-001", entity.getConversationId());
        assertEquals("dify-user-001", entity.getUserId());
        assertEquals("项目基本信息：北京滴普科技股份有限公司，一体化工业加工项目，成都", entity.getCustomerMessage());
        assertEquals("收到，已记录贵司项目基本信息。请问当前交流主要用于可研阶段，还是项目实施阶段？", entity.getCustomerReply());
        assertEquals("active", entity.getFlowStatus());
        assertEquals("Q2", entity.getCurrentQ());
        assertTrue(entity.getReportRecord().contains("\"question_code\":\"Q1\""));
        assertTrue(entity.getState().contains("\"flow_status\":\"active\""));
        assertTrue(entity.getReasoningSummary().contains("客户提供了公司名称"));
        assertTrue(entity.getDecision().contains("\"intent\":\"提交项目基本信息\""));
        assertNotNull(entity.getCreateTime());
    }

    @Test
    void saveTurnReusesConsulNoAndRefreshesConsulationWhenConversationAlreadyExists() {
        DifyReportServiceImpl service = new DifyReportServiceImpl(
                difyReportMapper, consulationService, consulationDetailMapper, difyChatSessionService, objectMapper);
        DifyReportSaveRequest request = buildRequest();

        Consulation existing = new Consulation();
        existing.setConversationId("conv-001");
        existing.setConsulNo("EXIST001");

        when(consulationService.getOne(any(), eq(false))).thenReturn(existing);
        when(consulationService.updateById(any(Consulation.class))).thenReturn(true);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(difyReportMapper.insert(any(DifyReport.class))).thenReturn(1);

        DifyReport saved = service.saveTurn(request);

        verify(consulationService, never()).insertConsul(any(Consulation.class));
        verify(consulationService).updateById(existing);

        ArgumentCaptor<ConsulationDetail> detailCaptor = ArgumentCaptor.forClass(ConsulationDetail.class);
        verify(consulationDetailMapper).insert(detailCaptor.capture());
        assertEquals("EXIST001", detailCaptor.getValue().getConsulNo());
        assertEquals("北京滴普科技股份有限公司", existing.getCompanyName());
        assertEquals("一体化工业加工项目", existing.getProjectName());
        assertEquals("active", existing.getFlowStatus());
        assertEquals("EXIST001", saved.getConsulNo());
    }

    @Test
    void saveTurnUsesChatSessionOwnerWhenChatSessionIdIsProvided() {
        DifyReportServiceImpl service = new DifyReportServiceImpl(
                difyReportMapper, consulationService, consulationDetailMapper, difyChatSessionService, objectMapper);
        DifyReportSaveRequest request = buildRequest();
        request.setChatSessionId("chat-session-001");
        request.setUserCode(null);
        request.setUserName(null);
        request.setUserPhone(null);
        request.setUserEmail(null);
        request.setCompanyName(null);

        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId("chat-session-001");
        session.setUserId(12);
        session.setUserCode("U9001");
        session.setUserName("李四");
        session.setUserPhone("13900000000");
        session.setUserEmail("lisi@example.com");
        session.setCompanyName("上海示例科技有限公司");

        when(consulationService.getOne(any(), eq(false))).thenReturn(null);
        when(consulationService.insertConsul(any(Consulation.class))).thenReturn("DIFY9001");
        when(difyChatSessionService.getByChatSessionId("chat-session-001")).thenReturn(session);
        when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        when(difyReportMapper.insert(any(DifyReport.class))).thenReturn(1);

        service.saveTurn(request);

        ArgumentCaptor<Consulation> consulationCaptor = ArgumentCaptor.forClass(Consulation.class);
        verify(consulationService).insertConsul(consulationCaptor.capture());
        Consulation consulation = consulationCaptor.getValue();

        assertEquals("U9001", consulation.getUserCode());
        assertEquals("李四", consulation.getUserName());
        assertEquals("13900000000", consulation.getUserPhone());
        assertEquals("lisi@example.com", consulation.getUserEmail());
        assertEquals("北京滴普科技股份有限公司", consulation.getCompanyName());
    }

    @Test
    void saveTurnRejectsInvalidChatSessionIdBeforeCreatingConsulation() {
        DifyReportServiceImpl service = new DifyReportServiceImpl(
                difyReportMapper, consulationService, consulationDetailMapper, difyChatSessionService, objectMapper);
        DifyReportSaveRequest request = buildRequest();
        request.setChatSessionId("missing-chat-session");
        request.setUserCode(null);
        request.setUserName(null);
        request.setUserPhone(null);
        request.setUserEmail(null);

        lenient().when(consulationService.getOne(any(), eq(false))).thenReturn(null);
        lenient().when(consulationService.insertConsul(any(Consulation.class))).thenReturn("DIFY001");
        lenient().when(consulationDetailMapper.insert(any(ConsulationDetail.class))).thenReturn(1);
        lenient().when(difyReportMapper.insert(any(DifyReport.class))).thenReturn(1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.saveTurn(request));

        assertTrue(exception.getMessage().contains("chatSessionId"));
        verify(consulationService, never()).insertConsul(any(Consulation.class));
        verify(consulationDetailMapper, never()).insert(any(ConsulationDetail.class));
        verify(difyReportMapper, never()).insert(any(DifyReport.class));
    }

    private DifyReportSaveRequest buildRequest() {
        ObjectNode extractedInformation = objectMapper.createObjectNode();
        extractedInformation.set("items", objectMapper.createArrayNode()
                .add(objectMapper.createObjectNode().put("key", "company_name").put("value", "北京滴普科技股份有限公司"))
                .add(objectMapper.createObjectNode().put("key", "project_name").put("value", "一体化工业加工项目"))
                .add(objectMapper.createObjectNode().put("key", "project_location").put("value", "成都")));
        extractedInformation.put("notes", "Q1信息已满足记录要求，未发现明显异常。");

        ObjectNode milestoneSnapshot = objectMapper.createObjectNode();
        milestoneSnapshot.put("arrival_time", "");
        milestoneSnapshot.put("project_stage", "");

        ObjectNode reportReasoningSummary = objectMapper.createObjectNode();
        reportReasoningSummary.put("answer_status", "有效");
        reportReasoningSummary.put("basis", "客户回复覆盖Q1核心字段：公司名称、项目名称、项目所在地。");
        reportReasoningSummary.put("next_action", "进入Q2");
        reportReasoningSummary.put("processing_type", "通过记录");

        ObjectNode reportRecord = objectMapper.createObjectNode();
        reportRecord.put("answer_status", "有效");
        reportRecord.put("customer_message_summary", "客户提供公司名称为北京滴普科技股份有限公司，项目名称为一体化工业加工项目，项目所在地为成都。");
        reportRecord.set("extracted_information", extractedInformation);
        reportRecord.set("milestone_snapshot", milestoneSnapshot);
        reportRecord.put("next_action", "进入Q2");
        reportRecord.put("processing_type", "通过记录");
        reportRecord.put("question_code", "Q1");
        reportRecord.set("reasoning_summary", reportReasoningSummary);
        reportRecord.put("retry_count", 0);
        reportRecord.put("skip_reason", "");
        reportRecord.put("skipped", "否");
        reportRecord.put("turn_no", 1);

        ObjectNode confirmedInformation = objectMapper.createObjectNode();
        confirmedInformation.put("company_name", "北京滴普科技股份有限公司");
        confirmedInformation.put("project_name", "一体化工业加工项目");
        confirmedInformation.put("project_location", "成都");
        confirmedInformation.put("project_stage", "");

        ObjectNode state = objectMapper.createObjectNode();
        state.put("flow_status", "active");
        state.put("current_q", "Q2");
        state.put("turn_no", 1);
        state.set("confirmed_information", confirmedInformation);
        state.set("milestones", milestoneSnapshot);

        ObjectNode reasoningSummary = objectMapper.createObjectNode();
        reasoningSummary.put("answer_status", "有效");
        reasoningSummary.put("basis", "客户提供了公司名称、项目名称和项目所在地。");
        reasoningSummary.put("next_action", "进入Q2，询问当前交流用于可研阶段还是项目实施阶段。");
        reasoningSummary.put("processing_type", "通过记录");

        ObjectNode decision = objectMapper.createObjectNode();
        decision.put("answer_status", "有效");
        decision.put("intent", "提交项目基本信息");
        decision.put("needs_website_retrieval", "否");
        decision.put("next_action", "进入Q2");
        decision.put("processing_type", "通过记录");

        DifyReportSaveRequest request = new DifyReportSaveRequest();
        request.setConversationId("conv-001");
        request.setUserId("dify-user-001");
        request.setUserCode("U1001");
        request.setUserName("张三");
        request.setUserPhone("13800000000");
        request.setUserEmail("zhangsan@example.com");
        request.setConsulType("Dify问答");
        request.setCustomerMessage("项目基本信息：北京滴普科技股份有限公司，一体化工业加工项目，成都");
        request.setCustomerReply("收到，已记录贵司项目基本信息。请问当前交流主要用于可研阶段，还是项目实施阶段？");
        request.setDisplayReply("收到，已记录贵司项目基本信息。请问当前交流主要用于可研阶段，还是项目实施阶段？");
        request.setReportRecord(reportRecord);
        request.setState(state);
        request.setReasoningSummary(reasoningSummary);
        request.setDecision(decision);
        request.setFlowStatus("active");
        request.setCurrentQ("Q2");
        return request;
    }
}
