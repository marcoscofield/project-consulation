package com.project.consulation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.domain.dto.DifyReportSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.DifyReport;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.DifyReportMapper;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.service.DifyReportService;
import com.project.consulation.untils.TimeUntil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dify 工作流报告保存服务实现。
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class DifyReportServiceImpl extends ServiceImpl<DifyReportMapper, DifyReport> implements DifyReportService {

    private final DifyReportMapper difyReportMapper;
    private final ConsulationService consulationService;
    private final ConsulationDetailMapper consulationDetailMapper;
    private final DifyChatSessionService difyChatSessionService;
    private final ObjectMapper objectMapper;

    public DifyReportServiceImpl(DifyReportMapper difyReportMapper,
                                 ConsulationService consulationService,
                                 ConsulationDetailMapper consulationDetailMapper,
                                 DifyChatSessionService difyChatSessionService,
                                 ObjectMapper objectMapper) {
        this.difyReportMapper = difyReportMapper;
        this.consulationService = consulationService;
        this.consulationDetailMapper = consulationDetailMapper;
        this.difyChatSessionService = difyChatSessionService;
        this.objectMapper = objectMapper;
    }

    @Override
    public DifyReport saveTurn(DifyReportSaveRequest request) {
        Consulation consulation = getOrCreateConsulation(request);
        String consulNo = consulation.getConsulNo();

        insertConsulationDetail(request, consulNo);

        DifyReport report = new DifyReport();
        report.setConversationId(request.getConversationId());
        report.setUserId(request.getUserId());
        report.setConsulNo(consulNo);
        report.setCustomerMessage(request.getCustomerMessage());
        report.setCustomerReply(firstNonBlank(request.getCustomerReply(), request.getDisplayReply()));
        report.setDisplayReply(firstNonBlank(request.getDisplayReply(), request.getCustomerReply()));
        report.setReportRecord(toJson(request.getReportRecord()));
        report.setState(toJson(request.getState()));
        report.setReasoningSummary(toJson(request.getReasoningSummary()));
        report.setDecision(toJson(request.getDecision()));
        report.setFlowStatus(resolveFlowStatus(request));
        report.setCurrentQ(resolveCurrentQ(request));
        report.setCreateTime(TimeUntil.now());

        difyReportMapper.insert(report);
        return report;
    }

    private Consulation getOrCreateConsulation(DifyReportSaveRequest request) {
        if (StringUtils.isBlank(request.getConversationId())) {
            throw new IllegalArgumentException("conversation_id 不能为空");
        }
        DifyChatSession chatSession = resolveChatSession(request);

        Consulation existing = consulationService.getOne(new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getConversationId, request.getConversationId())
                .eq(Consulation::getDr, 0), false);
        if (existing != null) {
            fillConsulationFromRequestAndModel(existing, request, chatSession);
            consulationService.updateById(existing);
            return existing;
        }

        Consulation consulation = new Consulation();
        consulation.setConversationId(request.getConversationId());
        fillConsulationFromRequestAndModel(consulation, request, chatSession);
        if (consulation.getDr() == null) {
            consulation.setDr(0);
        }
        String consulNo = consulationService.insertConsul(consulation);
        consulation.setConsulNo(consulNo);
        return consulation;
    }

    private void fillConsulationFromRequestAndModel(Consulation consulation,
                                                    DifyReportSaveRequest request,
                                                    DifyChatSession chatSession) {
        String userCode = firstNonBlank(
                sessionValue(chatSession, DifyChatSession::getUserCode),
                request.getUserCode(),
                request.getUserId(),
                consulation.getUserCode());
        if (StringUtils.isNotBlank(userCode)) {
            consulation.setUserCode(limit(userCode, 32));
        }
        String userName = firstNonBlank(
                sessionValue(chatSession, DifyChatSession::getUserName),
                request.getUserName(),
                consulation.getUserName(),
                request.getUserId());
        if (StringUtils.isNotBlank(userName)) {
            consulation.setUserName(limit(userName, 64));
        }
        String userPhone = firstNonBlank(sessionValue(chatSession, DifyChatSession::getUserPhone), request.getUserPhone());
        if (StringUtils.isNotBlank(userPhone)) {
            consulation.setUserPhone(limit(userPhone, 32));
        }
        String userEmail = firstNonBlank(sessionValue(chatSession, DifyChatSession::getUserEmail), request.getUserEmail());
        if (StringUtils.isNotBlank(userEmail)) {
            consulation.setUserEmail(limit(userEmail, 128));
        }

        String companyName = firstNonBlank(
                textPath(request.getState(), "confirmed_information", "company_name"),
                extractedItemValue(request.getReportRecord(), "company_name"),
                request.getCompanyName(),
                sessionValue(chatSession, DifyChatSession::getCompanyName),
                consulation.getCompanyName());
        if (StringUtils.isNotBlank(companyName)) {
            consulation.setCompanyName(limit(companyName, 128));
        }

        String consulType = firstNonBlank(request.getConsulType(), consulation.getConsulType(), "Dify问答");
        consulation.setConsulType(limit(consulType, 64));

        String projectName = firstNonBlank(
                textPath(request.getState(), "confirmed_information", "project_name"),
                extractedItemValue(request.getReportRecord(), "project_name"),
                consulation.getProjectName());
        if (StringUtils.isNotBlank(projectName)) {
            consulation.setProjectName(limit(projectName, 128));
        }

        String projectLocation = firstNonBlank(
                textPath(request.getState(), "confirmed_information", "project_location"),
                extractedItemValue(request.getReportRecord(), "project_location"),
                consulation.getProjectLocation());
        if (StringUtils.isNotBlank(projectLocation)) {
            consulation.setProjectLocation(limit(projectLocation, 255));
        }

        String projectStage = firstNonBlank(
                textPath(request.getState(), "confirmed_information", "project_stage"),
                textPath(request.getState(), "milestones", "project_stage"),
                textPath(request.getReportRecord(), "milestone_snapshot", "project_stage"),
                extractedItemValue(request.getReportRecord(), "project_stage"),
                consulation.getProjectStage());
        if (StringUtils.isNotBlank(projectStage)) {
            consulation.setProjectStage(limit(projectStage, 64));
        }

        String flowStatus = firstNonBlank(resolveFlowStatus(request), consulation.getFlowStatus());
        if (StringUtils.isNotBlank(flowStatus)) {
            consulation.setFlowStatus(limit(flowStatus, 64));
        }

        String currentQ = firstNonBlank(resolveCurrentQ(request), consulation.getCurrentQ());
        if (StringUtils.isNotBlank(currentQ)) {
            consulation.setCurrentQ(limit(currentQ, 32));
        }

        Integer turnNo = firstInteger(
                intPath(request.getReportRecord(), "turn_no"),
                intPath(request.getState(), "turn_no"),
                consulation.getTurnNo());
        if (turnNo != null) {
            consulation.setTurnNo(turnNo);
        }

        String lastCustomerMessage = firstNonBlank(request.getCustomerMessage(), textField(request.getReportRecord(), "customer_message_summary"));
        if (StringUtils.isNotBlank(lastCustomerMessage)) {
            consulation.setLastCustomerMessage(lastCustomerMessage);
        }

        String lastCustomerReply = firstNonBlank(request.getCustomerReply(), request.getDisplayReply());
        if (StringUtils.isNotBlank(lastCustomerReply)) {
            consulation.setLastCustomerReply(lastCustomerReply);
        }

        String confirmedInformation = toJson(nodePath(request.getState(), "confirmed_information"));
        if (StringUtils.isNotBlank(confirmedInformation)) {
            consulation.setConfirmedInformation(confirmedInformation);
        }

        String milestones = firstNonBlank(
                toJson(nodePath(request.getState(), "milestones")),
                toJson(nodePath(request.getReportRecord(), "milestone_snapshot")));
        if (StringUtils.isNotBlank(milestones)) {
            consulation.setMilestones(milestones);
        }
    }

    private DifyChatSession resolveChatSession(DifyReportSaveRequest request) {
        if (StringUtils.isBlank(request.getChatSessionId())) {
            if (!hasOwnerSnapshot(request)) {
                throw new IllegalArgumentException("chatSessionId 不能为空，Dify 咨询必须关联业务系统用户");
            }
            return null;
        }
        DifyChatSession chatSession = difyChatSessionService.getByChatSessionId(request.getChatSessionId());
        if (chatSession == null) {
            throw new IllegalArgumentException("chatSessionId 无效或已过期，无法关联业务系统用户");
        }
        return chatSession;
    }

    private boolean hasOwnerSnapshot(DifyReportSaveRequest request) {
        return StringUtils.isNotBlank(request.getUserCode())
                || StringUtils.isNotBlank(request.getUserName())
                || StringUtils.isNotBlank(request.getUserPhone())
                || StringUtils.isNotBlank(request.getUserEmail());
    }

    private String sessionValue(DifyChatSession chatSession, SessionStringGetter getter) {
        if (chatSession == null) {
            return null;
        }
        return getter.get(chatSession);
    }

    private void insertConsulationDetail(DifyReportSaveRequest request, String consulNo) {
        JsonNode reportRecord = request.getReportRecord();
        JsonNode reportReasoningSummary = firstNode(nodePath(reportRecord, "reasoning_summary"), request.getReasoningSummary());

        String questionCode = firstNonBlank(textField(reportRecord, "question_code", "question_no"), resolveCurrentQ(request));
        String answerStatus = firstNonBlank(
                textField(reportRecord, "answer_status", "answerStatus"),
                textField(reportReasoningSummary, "answer_status", "answerStatus"),
                textField(request.getDecision(), "answer_status", "answerStatus"));
        Integer retryCount = firstInteger(intPath(reportRecord, "retry_count"), intPath(request.getState(), "retry_count"));

        ConsulationDetail detail = ConsulationDetail.builder()
                .consulNo(consulNo)
                .conversationId(request.getConversationId())
                .userId(request.getUserId())
                .questionCode(questionCode)
                .currentQ(resolveCurrentQ(request))
                .turnNo(firstInteger(intPath(reportRecord, "turn_no"), intPath(request.getState(), "turn_no")))
                .flowStatus(resolveFlowStatus(request))
                .customerMessage(request.getCustomerMessage())
                .customerReply(firstNonBlank(request.getCustomerReply(), request.getDisplayReply()))
                .displayReply(firstNonBlank(request.getDisplayReply(), request.getCustomerReply()))
                .customerMessageSummary(textField(reportRecord, "customer_message_summary", "customerMessageSummary"))
                .answerStatus(answerStatus)
                .processingType(firstNonBlank(textField(reportRecord, "processing_type", "processingType"), textField(reportReasoningSummary, "processing_type", "processingType")))
                .nextAction(firstNonBlank(textField(reportRecord, "next_action", "nextAction"), textField(reportReasoningSummary, "next_action", "nextAction")))
                .extractedInformation(toJson(nodePath(reportRecord, "extracted_information")))
                .milestoneSnapshot(toJson(nodePath(reportRecord, "milestone_snapshot")))
                .reportRecord(toJson(reportRecord))
                .state(toJson(request.getState()))
                .reasoningSummary(toJson(reportReasoningSummary))
                .decision(toJson(request.getDecision()))
                .retryCount(retryCount)
                .skipped(textField(reportRecord, "skipped"))
                .skipReason(textField(reportRecord, "skip_reason", "skipReason"))
                .question(questionCode)
                .answer(request.getCustomerMessage())
                .advice(toJson(reportReasoningSummary))
                .isPass(normalizePass(answerStatus))
                .isSecondAnswer(normalizeSecondAnswer(retryCount))
                .createTime(TimeUntil.now())
                .dr(0)
                .build();
        consulationDetailMapper.insert(detail);
    }

    private String resolveFlowStatus(DifyReportSaveRequest request) {
        return firstNonBlank(request.getFlowStatus(), textField(request.getState(), "flow_status", "flowStatus"));
    }

    private String resolveCurrentQ(DifyReportSaveRequest request) {
        return firstNonBlank(request.getCurrentQ(), textField(request.getState(), "current_q", "currentQ"));
    }

    private String toJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Dify report JSON 序列化失败", e);
        }
    }

    private JsonNode firstNode(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node != null && !node.isNull()) {
                return node;
            }
        }
        return null;
    }

    private JsonNode nodePath(JsonNode node, String... path) {
        JsonNode current = node;
        for (String segment : path) {
            if (current == null || current.isNull()) {
                return null;
            }
            current = current.get(segment);
        }
        return current;
    }

    private String textPath(JsonNode node, String... path) {
        JsonNode value = nodePath(node, path);
        return nodeToText(value);
    }

    private String textField(JsonNode node, String... fieldNames) {
        if (node == null || node.isNull()) {
            return null;
        }
        for (String fieldName : fieldNames) {
            String value = nodeToText(node.get(fieldName));
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private String nodeToText(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isTextual()) {
            return value.asText();
        }
        if (value.isNumber() || value.isBoolean()) {
            return value.asText();
        }
        return value.toString();
    }

    private String extractedItemValue(JsonNode reportRecord, String key) {
        JsonNode items = nodePath(reportRecord, "extracted_information", "items");
        if (items == null || !items.isArray()) {
            return null;
        }
        for (JsonNode item : items) {
            if (key.equals(textField(item, "key"))) {
                return textField(item, "value");
            }
        }
        return null;
    }

    private Integer intPath(JsonNode node, String... path) {
        JsonNode value = nodePath(node, path);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isInt() || value.isLong()) {
            return value.asInt();
        }
        String text = nodeToText(value);
        if (StringUtils.isBlank(text)) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer firstInteger(Integer... values) {
        for (Integer value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private String normalizePass(String answerStatus) {
        if (StringUtils.isBlank(answerStatus)) {
            return null;
        }
        if ("有效".equals(answerStatus) || "通过".equals(answerStatus)) {
            return "通过";
        }
        if ("无效".equals(answerStatus) || "不通过".equals(answerStatus)) {
            return "不通过";
        }
        return answerStatus;
    }

    private String normalizeSecondAnswer(Integer retryCount) {
        return retryCount != null && retryCount > 0 ? "是" : "否";
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private interface SessionStringGetter {
        String get(DifyChatSession chatSession);
    }
}
