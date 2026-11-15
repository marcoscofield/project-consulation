package com.project.consulation.service.impl;


import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.domain.dto.ConsulationDetailSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ConsulationQuestion;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.domain.vo.ConsulationVo;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.enums.ConsulTypeEnum;
import com.project.consulation.mapper.ConsulNoSeqMapper;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ConsulationQuestionMapper;
import com.project.consulation.mapper.ReliabilityAnalysisMapper;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.ConsultSummaryService;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.untils.MessageUtil;
import com.project.consulation.untils.TimeUntil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:31
 * @Description: Consulation
 * @Version: 1.0
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class ConsulationServiceImpl extends ServiceImpl<ConsulationMapper, Consulation> implements ConsulationService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 与 Dify 状态机保持一致。主来源是 consulation_question 表；此处仅作为字典缺失时的兜底。
     */
    private static final Map<String, String> QUESTION_TEXT = createQuestionText();

    @Resource
    private ConsulationMapper consulationMapper;
    @Resource
    private ConsulNoSeqMapper consulNoSeqMapper;
    @Resource
    private ConsulationDetailMapper consulationDetailMapper;
    @Resource
    private ConsulationQuestionMapper consulationQuestionMapper;
    @Resource
    private ReliabilityAnalysisMapper reliabilityAnalysisMapper;
    @Resource
    private DifyChatSessionService difyChatSessionService;
    @Resource
    private ConsultSummaryService consultSummaryService;

    @Override
    public Page<CompanyVo> getConsulCompanyList(Integer pageNo, Integer pageSize) {
        Page<CompanyVo> page = new Page<>();
        //查询总数
        page.setTotal(consulationMapper.getConsulCompanyCount());
        //分页信息
        page.setRecords(consulationMapper.getConsulCompanyList((pageNo - 1) * pageSize, pageSize));
        return page;
    }

    @Override
    public Page<Consulation> getConsulByCompany(String companyName, Integer pageNo, Integer pageSize, String keyword) {
        Page<Consulation> page = new Page<>();
        page.setTotal(consulationMapper.getConsulCountByCompany(companyName, keyword));
        page.setRecords(consulationMapper.getConsulByCompany(companyName, (pageNo - 1) * pageSize, pageSize, keyword));
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String insertConsul(Consulation consulation) {
        log.info("insertConsul 开始: consulation={}", consulation);
        fillConsulationFromChatSession(consulation);
        log.info("insertConsul 关联会话后: consulation={}", consulation);
        if (StringUtils.isNotBlank(consulation.getConversationId())) {
            Consulation existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConversationId, consulation.getConversationId())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
            if (existing != null) {
                log.info("insertConsul 命中已有咨询记录: conversationId={}, existing={}",
                        consulation.getConversationId(), existing);
                return existing.getConsulNo();
            }
        }
        fillConsulationDefaults(consulation);
        consulation.setConsulNo(generateConsulNo(consulation.getUserCode()));
        consulation.setConsulTime(TimeUntil.now());
        log.info("insertConsul 准备写入主表: consulation={}", consulation);
        int result = consulationMapper.insert(consulation);
        log.info("insertConsul 写入主表完成: result={}, consulNo={}, consulation={}",
                result, consulation.getConsulNo(), consulation);
        return consulation.getConsulNo();
    }

    @Override
    public int insertConsulDetail(ConsulationDetailSaveRequest request) {
        log.info("insertConsulDetail 开始: request={}", request);
        ConsulationDetail consulationDetail = request == null ? new ConsulationDetail() : request.toEntity();
        Consulation consulation = fillConsulDetailFromDifyPayload(consulationDetail, request);
        validateRequiredDetailFields(consulationDetail);
        log.info("insertConsulDetail 解析 Dify 数据完成: matchedConsulation={}, detail={}",
                consulation, consulationDetail);
        int result = consulationDetailMapper.insert(consulationDetail);
        log.info("insertConsulDetail 写入明细完成: result={}, detail={}", result, consulationDetail);
        syncConsulationProjectSnapshotFromDetail(consulationDetail, consulation, request);
        syncConsulationStatusFromDetail(consulationDetail, consulation);
        log.info("insertConsulDetail 状态同步流程结束: result={}, detail={}", result, consulationDetail);
        return result;
    }

    @Override
    public Map<String, Object> getConsulDetail(String consulNo) {
        try {
            Consulation consulation = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>().eq(Consulation::getConsulNo, consulNo));
            if (consulation != null) {
                Map<String, Object> hashMap = new HashMap<>();
                ConsulationVo consulationVo = new ConsulationVo();
                BeanUtils.copyProperties(consulationVo, consulation);
                //获取通过的咨询数量
                Integer pass = defaultZero(consulationDetailMapper.getIsPassCount(consulNo, "通过"));
                //获取未通过的咨询数量
                Integer fail = defaultZero(consulationDetailMapper.getIsPassCount(consulNo, "不通过"));
                //获取多次澄清的咨询数量
                Integer multi = defaultZero(consulationDetailMapper.getIsSecondAnswerCount(consulNo));
                consulationVo.setPass(MessageUtil.get("consul.count", String.valueOf(pass)));
                consulationVo.setFail(MessageUtil.get("consul.count", String.valueOf(fail)));
                consulationVo.setMulti(MessageUtil.get("consul.count", String.valueOf(multi)));
                hashMap.put("basicInfo", consulationVo);

                ReliabilityAnalysis reliabilityAnalysis = reliabilityAnalysisMapper.selectOne(new LambdaQueryWrapper<ReliabilityAnalysis>().eq(ReliabilityAnalysis::getConsulNo, consulNo));
                if (reliabilityAnalysis != null) {
                    if (reliabilityAnalysis.getDetail().contains("`json")) {
                        String cleanedJson = reliabilityAnalysis.getDetail()
                                .trim()
                                .replaceAll("^(?:```(?:json)?\\s*)", "")
                                .replaceAll("\\s*```$", "");
                        JSONObject object = JSONObject.parseObject(cleanedJson);
                        hashMap.put("reliableInfo", object);
                    } else {
                        hashMap.put("reliableInfo", reliabilityAnalysis.getDetail());
                    }
                }
                List<ConsulationDetail> consulationDetails = consulationDetailMapper.selectList(
                        new LambdaQueryWrapper<ConsulationDetail>()
                                .eq(ConsulationDetail::getConsulNo, consulNo)
                                .eq(ConsulationDetail::getDr, 0));
                Map<String, String> questionTextByCode = queryQuestionTextMap(consulationDetails);
                List<Map<String, Object>> list = new ArrayList<>();
                Map<String, List<ConsulationDetail>> grouped = consulationDetails.stream()
                        .sorted(detailOrder())
                        .collect(Collectors.groupingBy(
                                this::questionGroupKey,
                                LinkedHashMap::new,
                                Collectors.collectingAndThen(
                                        Collectors.toList(),
                                        list1 -> {
                                            list1.sort(detailOrder());
                                            return list1;
                                        }
                                )
                        ));
                grouped.forEach((k, v) -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("question", displayQuestion(v.get(0), k, questionTextByCode));
                    String questionCode = questionCode(v.get(0));
                    if (StringUtils.isNotBlank(questionCode)) {
                        map.put("questionCode", questionCode);
                    }
                    map.put("answer", v);

                    ConsulationDetail consulationDetail = v.get(v.size() - 1);

                    map.put("isPass", consulationDetail.getIsPass());
                    map.put("isSecondAnswer", consulationDetail.getIsSecondAnswer());
                    // AI 按题总结结果（存于该题最后一轮明细行），供详情页逐题展示
                    map.put("aiSummary", consulationDetail.getAiSummary());
                    map.put("aiPass", consulationDetail.getAiPass());
                    map.put("aiReason", consulationDetail.getAiReason());
                    list.add(map);

                });
                hashMap.put("detailInfo", list);

                return hashMap;
            }
        } catch (Exception e) {
            log.error("获取咨询详情失败:{}", e);
        }
        return Collections.emptyMap();
    }

    @Override
    public boolean insertReliable(ReliabilityAnalysis reliabilityAnalysis) {
        reliabilityAnalysisMapper.insert(reliabilityAnalysis);
        return true;
    }

    @Override
    public List<Map<String, Object>> getConsulAnswers(String consulNo) {
        List<Map<String, Object>> list = new ArrayList<>();
        List<ConsulationDetail> consulationDetails = consulationDetailMapper.selectList(new LambdaQueryWrapper<ConsulationDetail>().eq(ConsulationDetail::getConsulNo, consulNo).eq(ConsulationDetail::getDr, 0));
        Map<String, String> questionTextByCode = queryQuestionTextMap(consulationDetails);

        Map<String, List<ConsulationDetail>> listMap = consulationDetails.stream()
                .collect(Collectors.groupingBy(
                        this::questionGroupKey,
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list1 -> {
                                    list1.sort(detailOrder());
                                    return list1;
                                }
                        )
                ))
                .entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getValue().get(0), detailOrder()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));


        // 获取所有键值对的条目集合
        List<Map.Entry<String, List<ConsulationDetail>>> entries = new ArrayList<>(listMap.entrySet());


        for (int i = 1; i <= entries.size(); i++) {
            Map.Entry<String, List<ConsulationDetail>> entry = entries.get(i - 1);
            List<ConsulationDetail> v = entry.getValue();
            String k = displayQuestion(v.get(0), entry.getKey(), questionTextByCode);

            Map<String, Object> map = new HashMap<>();
            map.put("问题" + i, k);

            for (int j = 1; j <= v.size(); j++) {
                ConsulationDetail answer = v.get(j - 1);
                map.put("回答" + j, firstNonBlank(answer.getAnswer(), answer.getCustomerMessage()));
                map.put("判定依据" + j, firstNonBlank(answer.getAdvice(), reasoningSummaryText(
                        readJsonIfJson(answer.getReasoningSummary()), answer.getReasoningSummary())));

            }
            list.add(map);
        }


        return list;
    }


    public String generateConsulNo(String userCode) {
        String seqDate = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        log.info("生成咨询编号开始: seqDate={}, userCode={}", seqDate, userCode);
        // 1. 确保当天的序号记录存在（当天首次咨询时初始化）
        consulNoSeqMapper.initSeqIfNotExists(seqDate);

        // 2. 递增序号
        consulNoSeqMapper.incrementSeq(seqDate);

        // 3. 获取最新序号
        Integer seq = consulNoSeqMapper.getSeqValue(seqDate);
        if (seq == null) {
            throw new RuntimeException("Failed to generate consultation number for date: " + seqDate);
        }

        // 4. 格式化：C + yyyyMMdd + 6 位递增流水号（000001 起）。
        String consulNo = String.format("C%s%06d", seqDate, seq);
        log.info("生成咨询编号完成: seqDate={}, userCode={}, seq={}, consulNo={}", seqDate, userCode, seq, consulNo);
        return consulNo;
    }

    private void fillConsulationDefaults(Consulation consulation) {
        consulation.setUserCode(limit(StringUtils.defaultIfBlank(consulation.getUserCode(), "DIFY"), 32));
        consulation.setUserName(limit(StringUtils.defaultIfBlank(consulation.getUserName(), consulation.getUserCode()), 64));
        consulation.setCompanyName(limit(StringUtils.defaultIfBlank(consulation.getCompanyName(), "Dify问答"), 128));
        consulation.setConsulType(limit(StringUtils.defaultIfBlank(consulation.getConsulType(),
                ConsulTypeEnum.CONSUL_NEED_PURCHASE_EQUIPMENT.getValue()), 64));
        if (consulation.getDr() == null) {
            consulation.setDr(0);
        }
    }

    private void fillConsulationFromChatSession(Consulation consulation) {
        if (consulation == null) {
            log.warn("关联 Dify 会话失败，咨询对象为空");
            return;
        }
        if (StringUtils.isBlank(consulation.getChatSessionId())) {
            if (StringUtils.isNotBlank(consulation.getConversationId()) && !hasOwnerSnapshot(consulation)) {
                log.warn("Dify 咨询缺少 chatSessionId 且没有业务用户快照: consulation={}", consulation);
                throw new IllegalArgumentException(MessageUtil.get("consul.chatSessionIdRequired"));
            }
            log.info("咨询记录无需通过 chatSessionId 补全用户信息: consulation={}", consulation);
            return;
        }

        log.info("根据 chatSessionId 查询 Dify 会话: chatSessionId={}, consulation={}",
                consulation.getChatSessionId(), consulation);
        DifyChatSession chatSession = difyChatSessionService.getByChatSessionId(consulation.getChatSessionId());
        if (chatSession == null) {
            log.warn("chatSessionId 无效或已过期: chatSessionId={}, consulation={}",
                    consulation.getChatSessionId(), consulation);
            throw new IllegalArgumentException(MessageUtil.get("consul.chatSessionInvalid"));
        }
        log.info("根据 chatSessionId 查询 Dify 会话成功: chatSession={}", chatSession);
        if (StringUtils.isBlank(consulation.getUserCode())) {
            consulation.setUserCode(limit(chatSession.getUserCode(), 32));
        }
        if (StringUtils.isBlank(consulation.getUserName())) {
            consulation.setUserName(limit(chatSession.getUserName(), 64));
        }
        if (StringUtils.isBlank(consulation.getUserPhone())) {
            consulation.setUserPhone(limit(chatSession.getUserPhone(), 32));
        }
        if (StringUtils.isBlank(consulation.getUserEmail())) {
            consulation.setUserEmail(limit(chatSession.getUserEmail(), 128));
        }
        if (StringUtils.isBlank(consulation.getCompanyName())) {
            consulation.setCompanyName(limit(chatSession.getCompanyName(), 128));
        }
        // 开场白：创建会话时前端按界面语言传入并存于会话映射，落库到咨询主表供报告首轮 AI 提问使用
        if (StringUtils.isBlank(consulation.getOpeningStatement())) {
            consulation.setOpeningStatement(chatSession.getOpeningStatement());
        }
        if (StringUtils.isNotBlank(consulation.getConversationId()) && !hasOwnerSnapshot(consulation)) {
            log.warn("chatSessionId 对应的业务用户信息不完整: chatSession={}, consulation={}",
                    chatSession, consulation);
            throw new IllegalArgumentException(MessageUtil.get("consul.chatSessionUserIncomplete"));
        }
        log.info("通过 Dify 会话补全咨询用户信息完成: chatSession={}, consulation={}", chatSession, consulation);
    }

    private boolean hasOwnerSnapshot(Consulation consulation) {
        return StringUtils.isNotBlank(consulation.getUserCode())
                || StringUtils.isNotBlank(consulation.getUserName())
                || StringUtils.isNotBlank(consulation.getUserPhone())
                || StringUtils.isNotBlank(consulation.getUserEmail());
    }

    private Consulation fillConsulDetailFromDifyPayload(ConsulationDetail detail, ConsulationDetailSaveRequest request) {
        if (detail == null) {
            log.warn("解析 Dify 明细失败，detail 为空");
            return null;
        }
        ConsulationDetailSaveRequest payload = request == null ? new ConsulationDetailSaveRequest() : request;
        log.info("解析 Dify 明细开始: conversationId={}, userId={}, rawReportRecord={}, rawState={}, rawStateJson={}, rawDecision={}, rawReasoningSummary={}",
                detail.getConversationId(), detail.getUserId(), payload.getReportRecord(), detail.getState(),
                payload.getStateJson(), payload.getDecision(), detail.getReasoningSummary());
        Consulation consulation = resolveConsulNoByConversationId(detail);
        normalizeDifyUserId(detail, consulation);
        normalizeStateJson(detail, payload);

        JsonNode reportRecord = readJson(payload.getReportRecord());
        JsonNode state = readJson(detail.getState());
        JsonNode decision = readJson(payload.getDecision());
        JsonNode reasoningSummary = firstNode(nodePath(reportRecord, "reasoning_summary"), readJsonIfJson(detail.getReasoningSummary()));

        // current_q 是状态机合并后的“下一题”。本轮问题必须优先取 report_record/process_records，
        // 没有这些字段时取主表保存的上一轮 current_q，不能直接把 current_q 当作本轮问题。
        String questionCode = resolveQuestionCode(detail, reportRecord, state, consulation);
        if (StringUtils.isBlank(questionCode)) {
            questionCode = "Q1";
        }
        detail.setQuestionCode(questionCode);

        String currentQ = firstFlowQuestion(
                detail.getCurrentQ(),
                textField(state, "current_q", "currentQ"));
        if (StringUtils.isBlank(currentQ)) {
            currentQ = firstFlowQuestion(consulation == null ? null : consulation.getCurrentQ(), questionCode);
        }
        detail.setCurrentQ(currentQ);

        Integer turnNo = firstInteger(detail.getTurnNo(), intPath(reportRecord, "turn_no"), intPath(state, "turn_no"));
        if (turnNo == null) {
            turnNo = consulation == null || consulation.getTurnNo() == null ? 1 : consulation.getTurnNo() + 1;
        }
        detail.setTurnNo(turnNo);

        String flowStatus = firstCleanValue(
                detail.getFlowStatus(),
                textField(state, "flow_status", "flowStatus"));
        if (StringUtils.isBlank(flowStatus)) {
            flowStatus = firstCleanValue(consulation == null ? null : consulation.getFlowStatus());
        }
        if (StringUtils.isBlank(flowStatus)) {
            flowStatus = "done".equalsIgnoreCase(currentQ) ? "finished"
                    : "HUMAN".equalsIgnoreCase(currentQ) ? "human" : "active";
        }
        detail.setFlowStatus(flowStatus);

        String customerMessageSummary = firstCleanValue(
                payload.getCustomerMessageSummary(),
                textField(reportRecord, "customer_message_summary", "customerMessageSummary"),
                textField(state, "customer_message_summary", "customerMessageSummary"),
                detail.getCustomerMessage());
        if (StringUtils.isBlank(detail.getCustomerMessage())) {
            detail.setCustomerMessage(firstCleanValue(
                    textField(reportRecord, "customer_message", "customerMessage"),
                    textField(state, "customer_message", "customerMessage")));
        }
        if (StringUtils.isBlank(detail.getCustomerReply())) {
            detail.setCustomerReply(firstCleanValue(
                    textField(reportRecord, "customer_reply", "customerReply", "display_reply", "displayReply"),
                    textField(decision, "customer_reply", "customerReply", "display_reply", "displayReply"),
                    textField(state, "customer_reply", "customerReply", "display_reply", "displayReply"),
                    payload.getDisplayReply()));
        }
        String displayReply = firstCleanValue(
                payload.getDisplayReply(),
                textField(reportRecord, "display_reply", "displayReply", "customer_reply", "customerReply"),
                textField(decision, "display_reply", "displayReply", "customer_reply", "customerReply"),
                detail.getCustomerReply());
        if (StringUtils.isBlank(detail.getCustomerReply()) && StringUtils.isNotBlank(displayReply)) {
            detail.setCustomerReply(displayReply);
        }

        String answerStatus = firstCleanValue(
                payload.getAnswerStatus(),
                textField(reportRecord, "answer_status", "answerStatus"),
                textField(reasoningSummary, "answer_status", "answerStatus"),
                textField(decision, "answer_status", "answerStatus"));
        if (StringUtils.isBlank(answerStatus)) {
            answerStatus = deriveAnswerStatus(decision, state);
        }

        String processingType = firstCleanValue(
                payload.getProcessingType(),
                textField(reportRecord, "processing_type", "processingType"),
                textField(reasoningSummary, "processing_type", "processingType"),
                textField(decision, "processing_type", "processingType"),
                deriveProcessingType(decision, state));

        String nextAction = firstCleanValue(
                payload.getNextAction(),
                textField(reportRecord, "next_action", "nextAction"),
                textField(reasoningSummary, "next_action", "nextAction"),
                textField(decision, "next_action", "nextAction"),
                textField(decision, "action"),
                currentQ.equals(questionCode) ? null : "进入" + currentQ);

        String extractedInformation = firstCleanValue(
                payload.getExtractedInformation(),
                toJson(nodePath(reportRecord, "extracted_information")));
        String milestoneSnapshot = firstCleanValue(
                payload.getMilestoneSnapshot(),
                toJson(nodePath(reportRecord, "milestone_snapshot")));
        if (StringUtils.isBlank(detail.getReasoningSummary())) {
            detail.setReasoningSummary(toJson(reasoningSummary));
        }

        Integer retryCount = firstInteger(
                payload.getRetryCount(),
                intPath(reportRecord, "retry_count"),
                intPath(state, "retry_count"),
                intPath(state, "pending_clarification", "attempts"),
                intPath(state, "no_progress_streak"));
        if (retryCount == null && consulation != null
                && questionCode.equals(normalizeQuestionCode(consulation.getCurrentQ()))
                && consulation.getTurnNo() != null && turnNo > consulation.getTurnNo()) {
            retryCount = 1;
        }

        String skipped = firstCleanValue(payload.getSkipped(), textField(reportRecord, "skipped"));
        String skipReason = firstCleanValue(payload.getSkipReason(), textField(reportRecord, "skip_reason", "skipReason"));
        detail.setQuestion(resolveQuestionText(questionCode, detail.getQuestion()));
        if (StringUtils.isBlank(detail.getCustomerMessage()) && StringUtils.isNotBlank(detail.getAnswer())) {
            detail.setCustomerMessage(detail.getAnswer());
        }
        if (StringUtils.isBlank(detail.getAnswer())) {
            detail.setAnswer(detail.getCustomerMessage());
        }
        if (StringUtils.isBlank(detail.getAdvice())) {
            detail.setAdvice(reasoningSummaryText(reasoningSummary, detail.getReasoningSummary()));
        }
        if (StringUtils.isBlank(detail.getIsPass())) {
            detail.setIsPass(normalizePass(answerStatus));
        }
        if (StringUtils.isBlank(detail.getIsSecondAnswer())) {
            detail.setIsSecondAnswer(normalizeSecondAnswer(retryCount));
        }
        if (StringUtils.isBlank(detail.getCreateTime())) {
            detail.setCreateTime(TimeUntil.now());
        }
        if (detail.getDr() == null) {
            detail.setDr(0);
        }
        log.info("解析 Dify 明细完成: consulNo={}, conversationId={}, questionCode={}, currentQ={}, turnNo={}, flowStatus={}, "
                        + "answerStatus={}, processingType={}, nextAction={}, customerMessageSummary={}, "
                        + "customerMessage={}, customerReply={}, displayReply={}, extractedInformation={}, "
                        + "milestoneSnapshot={}, skipped={}, skipReason={}, detail={}",
                detail.getConsulNo(), detail.getConversationId(), detail.getQuestionCode(), detail.getCurrentQ(),
                detail.getTurnNo(), detail.getFlowStatus(), answerStatus, processingType,
                nextAction, customerMessageSummary, detail.getCustomerMessage(), detail.getCustomerReply(),
                displayReply, extractedInformation, milestoneSnapshot, skipped, skipReason, detail);
        return consulation;
    }

    private void validateRequiredDetailFields(ConsulationDetail detail) {
        if (detail == null) {
            throw new IllegalArgumentException(MessageUtil.get("consul.detailRequired"));
        }
        if (StringUtils.isBlank(detail.getCustomerMessage()) && StringUtils.isBlank(detail.getAnswer())) {
            log.warn("Dify 明细缺少客户本轮输入，拒绝写入残缺数据: detail={}", detail);
            throw new IllegalArgumentException(MessageUtil.get("consul.customerMessageRequired"));
        }
    }

    private void normalizeStateJson(ConsulationDetail detail, ConsulationDetailSaveRequest request) {
        if (detail == null) {
            return;
        }
        String state = cleanPayloadValue(detail.getState());
        String stateJson = cleanPayloadValue(request == null ? null : request.getStateJson());
        if (StringUtils.isNotBlank(stateJson)) {
            detail.setState(stateJson);
        } else if (StringUtils.isBlank(state)) {
            detail.setState(null);
        }
    }

    private void normalizeDifyUserId(ConsulationDetail detail, Consulation consulation) {
        if (detail == null || consulation == null || StringUtils.isBlank(detail.getUserId())
                || StringUtils.isBlank(consulation.getUserCode())) {
            return;
        }
        String userId = detail.getUserId();
        if (!StringUtils.startsWith(userId, "business_user_")) {
            return;
        }
        String chatSessionId = StringUtils.substringAfterLast(userId, "_");
        if (StringUtils.isBlank(chatSessionId) || userId.equals(chatSessionId)) {
            return;
        }
        String normalizedUserId = consulation.getUserCode() + "_" + chatSessionId;
        detail.setUserId(limit(normalizedUserId, 128));
        log.info("归一化 Dify user_id: originalUserId={}, normalizedUserId={}, consulation={}",
                userId, detail.getUserId(), consulation);
    }

    private Consulation resolveConsulNoByConversationId(ConsulationDetail detail) {
        Consulation existing = null;
        if (StringUtils.isNotBlank(detail.getConversationId())) {
            log.info("根据 conversationId 反查咨询主表开始: conversationId={}", detail.getConversationId());
            existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConversationId, detail.getConversationId())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
        }
        if (existing == null && StringUtils.isNotBlank(detail.getConsulNo())) {
            log.info("根据 consulNo 反查咨询主表开始: consulNo={}", detail.getConsulNo());
            existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConsulNo, detail.getConsulNo())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
        }
        if (existing != null && StringUtils.isNotBlank(existing.getConsulNo())) {
            detail.setConsulNo(existing.getConsulNo());
            log.info("反查咨询主表成功: conversationId={}, consulNo={}, consulation={}",
                    detail.getConversationId(), detail.getConsulNo(), existing);
        } else if (StringUtils.isBlank(detail.getConversationId()) && StringUtils.isBlank(detail.getConsulNo())) {
            log.warn("Dify 明细同时缺少 conversationId 和 consulNo，无法反查咨询主表: detail={}", detail);
        } else {
            log.warn("Dify 明细未找到对应咨询主表: conversationId={}, consulNo={}, detail={}",
                    detail.getConversationId(), detail.getConsulNo(), detail);
        }
        return existing;
    }

    private void syncConsulationProjectSnapshotFromDetail(ConsulationDetail detail, Consulation consulation,
                                                          ConsulationDetailSaveRequest request) {
        if (detail == null) {
            log.info("跳过项目信息同步: detail 为空");
            return;
        }

        Consulation existing = consulation;
        if (existing == null && StringUtils.isNotBlank(detail.getConsulNo())) {
            log.info("项目信息同步，按 consulNo 反查咨询主表: consulNo={}, detail={}", detail.getConsulNo(), detail);
            existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConsulNo, detail.getConsulNo())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
        }
        if (existing == null) {
            log.warn("项目信息同步失败，未找到咨询主表: detail={}", detail);
            return;
        }

        JsonNode state = readJson(detail.getState());
        JsonNode confirmedInformation = nodePath(state, "confirmed_information");
        JsonNode milestones = nodePath(state, "milestones");
        JsonNode reportRecord = readJson(request == null ? null : request.getReportRecord());
        JsonNode extractedInformation = firstNode(
                readJson(request == null ? null : request.getExtractedInformation()),
                nodePath(reportRecord, "extracted_information"));
        JsonNode milestoneSnapshot = firstNode(
                readJson(request == null ? null : request.getMilestoneSnapshot()),
                nodePath(reportRecord, "milestone_snapshot"));

        boolean changed = false;
        changed |= setCompanyNameIfPresent(existing, firstNonBlank(
                textField(confirmedInformation, "company_name", "companyName", "公司名称"),
                textFromExtractedInformation(extractedInformation, "company_name", "companyName", "公司名称")));
        changed |= setProjectNameIfPresent(existing, firstNonBlank(
                textField(confirmedInformation, "project_name", "projectName", "项目名称"),
                textFromExtractedInformation(extractedInformation, "project_name", "projectName", "项目名称")));
        changed |= setProjectLocationIfPresent(existing, firstNonBlank(
                textField(confirmedInformation, "project_location", "projectLocation", "项目所在地", "项目地点"),
                textFromExtractedInformation(extractedInformation, "project_location", "projectLocation", "项目所在地", "项目地点")));
        changed |= setProjectStageIfPresent(existing, firstNonBlank(
                textField(confirmedInformation, "project_stage", "projectStage", "项目阶段"),
                textField(milestones, "project_stage", "projectStage", "项目阶段"),
                textField(milestoneSnapshot, "project_stage", "projectStage", "项目阶段"),
                textFromExtractedInformation(extractedInformation, "project_stage", "projectStage", "项目阶段")));

        String confirmedInformationJson = toJson(confirmedInformation);
        if (StringUtils.isNotBlank(confirmedInformationJson)) {
            existing.setConfirmedInformation(confirmedInformationJson);
            changed = true;
        }
        String milestonesJson = toJson(milestones);
        if (StringUtils.isNotBlank(milestonesJson)) {
            existing.setMilestones(milestonesJson);
            changed = true;
        }
        changed |= applyDetailProgress(existing, detail);

        if (!changed) {
            log.info("项目信息同步跳过，未解析到可回写字段: detail={}", detail);
            return;
        }

        int updateResult = consulationMapper.updateById(existing);
        log.info("项目信息同步完成: updateResult={}, consulation={}, detail={}",
                updateResult, existing, detail);
    }

    private void syncConsulationStatusFromDetail(ConsulationDetail detail, Consulation consulation) {
        if (detail == null || !"done".equalsIgnoreCase(StringUtils.trimToEmpty(detail.getCurrentQ()))) {
            log.info("跳过咨询完成状态同步: currentQ={}, detail={}", detail == null ? null : detail.getCurrentQ(), detail);
            return;
        }
        Consulation existing = consulation;
        if (existing == null && StringUtils.isNotBlank(detail.getConsulNo())) {
            log.info("current_q=done，按 consulNo 反查咨询主表: consulNo={}, detail={}", detail.getConsulNo(), detail);
            existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConsulNo, detail.getConsulNo())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
        }
        if (existing == null) {
            log.warn("current_q=done 但未找到可更新的咨询主表: detail={}", detail);
            return;
        }

        String beforeStatus = existing.getConsulStatus();
        log.info("current_q=done，准备同步咨询主表状态: beforeStatus={}, consulationBefore={}, detail={}",
                beforeStatus, existing, detail);
        applyDetailProgress(existing, detail);
        existing.setConsulStatus(ConsulStatusEnum.FILL_COMPLETE.getValue());
        if (StringUtils.isNotBlank(existing.getConsulTime())) {
            existing.setCostTime(TimeUntil.calculateTimeDifference(existing.getConsulTime(), TimeUntil.now()));
        }
        int updateResult = consulationMapper.updateById(existing);
        log.info("current_q=done，同步咨询主表状态完成: updateResult={}, beforeStatus={}, afterStatus={}, consulationAfter={}",
                updateResult, beforeStatus, existing.getConsulStatus(), existing);
        if (updateResult > 0) {
            log.info("current_q=done，触发咨询总结判定与通知: consulNo={}", existing.getConsulNo());
            consultSummaryService.triggerSummarizeAsync(existing.getConsulNo());
        }
    }

    private boolean applyDetailProgress(Consulation consulation, ConsulationDetail detail) {
        boolean changed = false;
        if (StringUtils.isNotBlank(detail.getCurrentQ())) {
            consulation.setCurrentQ(detail.getCurrentQ());
            changed = true;
        }
        if (StringUtils.isNotBlank(detail.getFlowStatus())) {
            consulation.setFlowStatus(detail.getFlowStatus());
            changed = true;
        }
        if (detail.getTurnNo() != null) {
            consulation.setTurnNo(detail.getTurnNo());
            changed = true;
        }
        if (StringUtils.isNotBlank(detail.getCustomerMessage())) {
            consulation.setLastCustomerMessage(detail.getCustomerMessage());
            changed = true;
        }
        if (StringUtils.isNotBlank(detail.getCustomerReply())) {
            consulation.setLastCustomerReply(detail.getCustomerReply());
            changed = true;
        }
        return changed;
    }

    private boolean setCompanyNameIfPresent(Consulation consulation, String companyName) {
        if (StringUtils.isBlank(companyName)) {
            return false;
        }
        consulation.setCompanyName(limit(companyName, 128));
        return true;
    }

    private boolean setProjectNameIfPresent(Consulation consulation, String projectName) {
        if (StringUtils.isBlank(projectName)) {
            return false;
        }
        consulation.setProjectName(limit(projectName, 128));
        return true;
    }

    private boolean setProjectLocationIfPresent(Consulation consulation, String projectLocation) {
        if (StringUtils.isBlank(projectLocation)) {
            return false;
        }
        consulation.setProjectLocation(limit(projectLocation, 255));
        return true;
    }

    private boolean setProjectStageIfPresent(Consulation consulation, String projectStage) {
        if (StringUtils.isBlank(projectStage)) {
            return false;
        }
        consulation.setProjectStage(limit(projectStage, 64));
        return true;
    }

    private String resolveQuestionCode(ConsulationDetail detail, JsonNode reportRecord,
                                      JsonNode state, Consulation consulation) {
        String processQuestion = lastProcessQuestionCode(reportRecord);
        if (StringUtils.isBlank(processQuestion)) {
            processQuestion = lastProcessQuestionCode(state);
        }
        String finalQuestion = firstQuestionCode(
                detail.getQuestionCode(),
                processQuestion,
                textField(reportRecord, "question_code", "question_no", "evaluated_q", "source_q"),
                textField(state, "evaluated_q", "source_q", "previous_q", "current_q_before"));
        if (StringUtils.isNotBlank(finalQuestion)) {
            return finalQuestion;
        }

        String previousQuestion = normalizeQuestionCode(consulation == null ? null : consulation.getCurrentQ());
        if (StringUtils.isNotBlank(previousQuestion)) {
            return previousQuestion;
        }

        // 首轮主表还没有 current_q 时，根据状态机输出的下一题回溯一题；Q1 或无法识别时仍按 Q1 记录。
        String nextQuestion = firstFlowQuestion(
                detail.getCurrentQ(),
                textField(state, "current_q", "currentQ"));
        return previousQuestionCode(nextQuestion);
    }

    private String lastProcessQuestionCode(JsonNode node) {
        JsonNode records = nodePath(node, "process_records");
        if (records == null || !records.isArray()) {
            return null;
        }
        for (int i = records.size() - 1; i >= 0; i--) {
            JsonNode record = records.get(i);
            String code = firstQuestionCode(
                    textField(record, "question_code", "question_no", "evaluated_q", "source_q"));
            if (StringUtils.isNotBlank(code)) {
                return code;
            }
        }
        return null;
    }

    private String firstQuestionCode(String... values) {
        for (String value : values) {
            String code = normalizeQuestionCode(value);
            if (StringUtils.isNotBlank(code)) {
                return code;
            }
        }
        return null;
    }

    private String normalizeQuestionCode(String value) {
        String cleaned = cleanPayloadValue(value);
        if (StringUtils.isBlank(cleaned)) {
            return null;
        }
        cleaned = cleaned.toUpperCase(Locale.ROOT);
        return isQuestionCode(cleaned) ? cleaned : null;
    }

    private String firstFlowQuestion(String... values) {
        for (String value : values) {
            String cleaned = cleanPayloadValue(value);
            if (StringUtils.isBlank(cleaned)) {
                continue;
            }
            if (isQuestionCode(cleaned)) {
                return cleaned.toUpperCase(Locale.ROOT);
            }
            if ("DONE".equalsIgnoreCase(cleaned)) {
                return "done";
            }
            if ("HUMAN".equalsIgnoreCase(cleaned)) {
                return "HUMAN";
            }
        }
        return null;
    }

    private String previousQuestionCode(String nextQuestion) {
        String normalized = firstFlowQuestion(nextQuestion);
        if (StringUtils.isBlank(normalized) || "Q1".equals(normalized)) {
            return "Q1";
        }
        if ("done".equalsIgnoreCase(normalized)) {
            return "Q8";
        }
        if ("HUMAN".equalsIgnoreCase(normalized)) {
            return "Q1";
        }
        try {
            int number = Integer.parseInt(normalized.substring(1));
            return number <= 1 ? "Q1" : "Q" + (number - 1);
        } catch (NumberFormatException ignored) {
            return "Q1";
        }
    }

    private boolean isQuestionCode(String value) {
        return value != null && value.matches("Q[1-8]");
    }

    private String cleanPayloadValue(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String cleaned = value.trim();
        if (isPlaceholder(cleaned)) {
            return null;
        }
        return cleaned;
    }

    private String firstCleanValue(String... values) {
        for (String value : values) {
            String cleaned = cleanPayloadValue(value);
            if (StringUtils.isNotBlank(cleaned)) {
                return cleaned;
            }
        }
        return null;
    }

    private boolean isPlaceholder(String value) {
        if (StringUtils.isBlank(value)) {
            return false;
        }
        String trimmed = value.trim();
        return "/".equals(trimmed)
                || "-".equals(trimmed)
                || "null".equalsIgnoreCase(trimmed)
                || (trimmed.startsWith("{{") && trimmed.endsWith("}}"))
                || trimmed.contains("llm.structured_output");
    }

    private String deriveAnswerStatus(JsonNode decision, JsonNode state) {
        String action = firstCleanValue(textField(decision, "action", "next_action"));
        String signal = firstCleanValue(
                textField(decision, "turn_signal", "turnSignal"),
                textField(state, "last_turn_signal", "lastTurnSignal"));
        if ("progress".equalsIgnoreCase(signal)
                || "advance".equalsIgnoreCase(action)
                || "close_advance".equalsIgnoreCase(action)
                || "finish".equalsIgnoreCase(action)) {
            return "有效";
        }
        if ("no_progress".equalsIgnoreCase(signal)
                || signal != null && signal.toLowerCase(Locale.ROOT).startsWith("stop_")
                || "ask_followup".equalsIgnoreCase(action)
                || "reask_q1".equalsIgnoreCase(action)) {
            return "无效";
        }
        return null;
    }

    private String deriveProcessingType(JsonNode decision, JsonNode state) {
        String action = firstCleanValue(
                textField(decision, "action", "next_action"),
                textField(state, "action", "last_action"));
        if ("advance".equalsIgnoreCase(action) || "finish".equalsIgnoreCase(action)) {
            return "通过记录";
        }
        if ("close_advance".equalsIgnoreCase(action)) {
            return "关闭当前问题后推进";
        }
        if ("ask_followup".equalsIgnoreCase(action) || "reask_q1".equalsIgnoreCase(action)) {
            return "补充澄清";
        }
        if ("transfer_human".equalsIgnoreCase(action)) {
            return "转人工";
        }
        return null;
    }

    private String reasoningSummaryText(JsonNode reasoningSummary, String rawReasoningSummary) {
        if (reasoningSummary != null && reasoningSummary.isTextual()) {
            return reasoningSummary.asText();
        }
        String text = firstCleanValue(
                textField(reasoningSummary, "basis", "claim_summary", "summary", "reason", "description"));
        if (StringUtils.isNotBlank(text)) {
            return text;
        }
        String raw = cleanPayloadValue(rawReasoningSummary);
        return raw == null || (raw.startsWith("{") && raw.endsWith("}")) ? raw : raw;
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String questionCode(ConsulationDetail detail) {
        return firstQuestionCode(detail.getQuestionCode(), detail.getQuestion());
    }

    private String questionGroupKey(ConsulationDetail detail) {
        String code = questionCode(detail);
        if (StringUtils.isNotBlank(code)) {
            return code;
        }
        String question = cleanPayloadValue(detail.getQuestion());
        if (StringUtils.isNotBlank(question)) {
            return question;
        }
        return detail.getTurnNo() == null ? String.valueOf(detail.getId()) : "TURN_" + detail.getTurnNo();
    }

    private String displayQuestion(ConsulationDetail detail, String groupKey, Map<String, String> questionTextByCode) {
        String code = questionCode(detail);
        String questionText = questionTextByCode == null ? null : questionTextByCode.get(code);
        if (StringUtils.isNotBlank(questionText)) {
            return questionText;
        }
        if (StringUtils.isNotBlank(code) && QUESTION_TEXT.containsKey(code)) {
            return MessageUtil.getOrDefault("question." + code.toLowerCase(Locale.ROOT), QUESTION_TEXT.get(code));
        }
        String question = cleanPayloadValue(detail.getQuestion());
        return StringUtils.defaultIfBlank(question, groupKey);
    }

    private String resolveQuestionText(String questionCode, String existingQuestion) {
        String normalizedCode = normalizeQuestionCode(questionCode);
        if (StringUtils.isNotBlank(normalizedCode)) {
            String questionText = QUESTION_TEXT.containsKey(normalizedCode)
                    ? MessageUtil.getOrDefault("question." + normalizedCode.toLowerCase(Locale.ROOT), QUESTION_TEXT.get(normalizedCode))
                    : null;
            if (StringUtils.isBlank(questionText) && consulationQuestionMapper != null) {
                ConsulationQuestion question = consulationQuestionMapper.selectOne(new LambdaQueryWrapper<ConsulationQuestion>()
                        .eq(ConsulationQuestion::getQuestionCode, normalizedCode)
                        .eq(ConsulationQuestion::getStatus, "ACTIVE")
                        .eq(ConsulationQuestion::getDr, 0)
                        .last("limit 1"));
                if (question != null) {
                    questionText = cleanPayloadValue(question.getQuestionText());
                }
            }
            if (StringUtils.isNotBlank(questionText)) {
                return questionText;
            }
        }

        String fallbackQuestion = cleanPayloadValue(existingQuestion);
        if (StringUtils.isNotBlank(fallbackQuestion) && !isQuestionCode(fallbackQuestion)) {
            return fallbackQuestion;
        }
        return null;
    }

    private Map<String, String> queryQuestionTextMap(List<ConsulationDetail> details) {
        if (details == null || details.isEmpty() || consulationQuestionMapper == null) {
            return Collections.emptyMap();
        }
        Set<String> questionCodes = details.stream()
                .map(this::questionCode)
                .filter(StringUtils::isNotBlank)
                .map(this::normalizeQuestionCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (questionCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ConsulationQuestion> questions = consulationQuestionMapper.selectList(
                new LambdaQueryWrapper<ConsulationQuestion>()
                        .in(ConsulationQuestion::getQuestionCode, questionCodes)
                        .eq(ConsulationQuestion::getStatus, "ACTIVE")
                        .eq(ConsulationQuestion::getDr, 0));
        if (questions == null || questions.isEmpty()) {
            return Collections.emptyMap();
        }
        return questions.stream()
                .filter(question -> StringUtils.isNotBlank(question.getQuestionCode()))
                .filter(question -> StringUtils.isNotBlank(question.getQuestionText()))
                .collect(Collectors.toMap(
                        question -> normalizeQuestionCode(question.getQuestionCode()),
                        question -> cleanPayloadValue(question.getQuestionText()),
                        (existing, replacement) -> existing,
                        LinkedHashMap::new));
    }

    private Comparator<ConsulationDetail> detailOrder() {
        return Comparator.comparing(ConsulationDetail::getTurnNo,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ConsulationDetail::getId,
                        Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private JsonNode readJson(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        String trimmed = json.trim();
        if (!looksLikeJson(trimmed) && isPlaceholder(trimmed)) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.warn("Dify JSON 解析失败: json={}", json, e);
            return null;
        }
    }

    private JsonNode readJsonIfJson(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        String trimmed = json.trim();
        return looksLikeJson(trimmed) ? readJson(trimmed) : null;
    }

    private boolean looksLikeJson(String value) {
        return StringUtils.isNotBlank(value)
                && (value.startsWith("{") || value.startsWith("["));
    }

    private String toJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(MessageUtil.get("consul.serializeFailed"), e);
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

    private String textFromExtractedInformation(JsonNode extractedInformation, String... keys) {
        String directValue = textField(extractedInformation, keys);
        if (StringUtils.isNotBlank(directValue)) {
            return directValue;
        }
        if (extractedInformation == null || extractedInformation.isNull()) {
            return null;
        }

        JsonNode items = extractedInformation.isArray() ? extractedInformation : extractedInformation.get("items");
        if (items == null || !items.isArray()) {
            return null;
        }
        for (JsonNode item : items) {
            String key = textField(item, "key", "name", "field");
            if (!matchesAnyKey(key, keys)) {
                continue;
            }
            String value = textField(item, "value", "text");
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private boolean matchesAnyKey(String actual, String... expectedKeys) {
        if (StringUtils.isBlank(actual)) {
            return false;
        }
        for (String expectedKey : expectedKeys) {
            if (StringUtils.equalsIgnoreCase(StringUtils.trim(actual), StringUtils.trim(expectedKey))) {
                return true;
            }
        }
        return false;
    }

    private String nodeToText(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isTextual() || value.isNumber() || value.isBoolean()) {
            return value.asText();
        }
        return value.toString();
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

    private static Map<String, String> createQuestionText() {
        Map<String, String> questions = new LinkedHashMap<>();
        questions.put("Q1", "麻烦您先提供一下项目基本情况，包括公司名称、项目名称和项目所在地，方便我们后续推进相关工作");
        questions.put("Q2", "请问当前交流主要用于可研阶段，还是项目实施阶段？");
        questions.put("Q3", "想了解一下，购买我司设备所需要的资金来源大约何时可以落实？");
        questions.put("Q4", "想了解一下，项目预计在哪年哪月正式投产？");
        questions.put("Q5", "想了解一下，项目土建预计在哪年哪月开始？土建周期大概多少个月？");
        questions.put("Q6", "想请教一下，针对本项目涉及我司设备的采购部分，贵司预计什么时候可以完成招标或相应的采购决策流程?如果目前还没有明确时间，提供大致时间范围也可以。");
        questions.put("Q7", "贵司是否已委托行业内设计院进行工艺设计？何时可以提供询价数据单？贵方的询价数据单是基于过滤工艺段的工艺计算还是中试实验？");
        questions.put("Q8", "我们想了解一下贵司是否有国际贸易的经验？是否可以自行进口大型设备？是否具备开立信用证付款的能力？");
        return Collections.unmodifiableMap(questions);
    }

}
