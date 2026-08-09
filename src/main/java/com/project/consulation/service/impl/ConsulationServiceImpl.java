package com.project.consulation.service.impl;


import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.domain.vo.ConsulationVo;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.enums.ConsulTypeEnum;
import com.project.consulation.mapper.ConsulNoSeqMapper;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ReliabilityAnalysisMapper;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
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

    @Resource
    private ConsulationMapper consulationMapper;
    @Resource
    private ConsulNoSeqMapper consulNoSeqMapper;
    @Resource
    private ConsulationDetailMapper consulationDetailMapper;
    @Resource
    private ReliabilityAnalysisMapper reliabilityAnalysisMapper;
    @Resource
    private DifyChatSessionService difyChatSessionService;

    @Override
    public Page<CompanyVo> getConsulCompanyList(Integer pageNo, Integer pageSize) {
        Page<CompanyVo> page = new Page<>();
        //查询总数
        page.setTotal(consulationMapper.getConsulCompanyCount());
        //分页信息
        page.setRecords(consulationMapper.getConsulCompanyList(pageNo - 1, pageSize));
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
    public int insertConsulDetail(ConsulationDetail consulationDetail) {
        log.info("insertConsulDetail 开始: detail={}", consulationDetail);
        Consulation consulation = fillConsulDetailFromDifyPayload(consulationDetail);
        log.info("insertConsulDetail 解析 Dify 数据完成: matchedConsulation={}, detail={}",
                consulation, consulationDetail);
        int result = consulationDetailMapper.insert(consulationDetail);
        log.info("insertConsulDetail 写入明细完成: result={}, detail={}", result, consulationDetail);
        syncConsulationProjectSnapshotFromDetail(consulationDetail, consulation);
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
                Integer pass = consulationDetailMapper.getIsPassCount(consulNo, "通过");
                //获取未通过的咨询数量
                Integer fail = consulationDetailMapper.getIsPassCount(consulNo, "不通过");
                //获取多次澄清的咨询数量
                Integer multi = consulationDetailMapper.getIsSecondAnswerCount(consulNo);
                consulationVo.setPass(pass + "个");
                consulationVo.setFail(fail + "个");
                consulationVo.setMulti(multi + "个");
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
                List<ConsulationDetail> consulationDetails = consulationDetailMapper.selectList(new LambdaQueryWrapper<ConsulationDetail>().eq(ConsulationDetail::getConsulNo, consulNo));
                List<Map<String, Object>> list = new ArrayList<>();
                Map<String, List<ConsulationDetail>> grouped = consulationDetails.stream()
                        .sorted(Comparator.comparing(ConsulationDetail::getId)) // 全局
                        .collect(Collectors.groupingBy(
                                ConsulationDetail::getQuestion,
                                TreeMap::new,
                                Collectors.collectingAndThen(
                                        Collectors.toList(),
                                        list1 -> {
                                            list1.sort(Comparator.comparing(ConsulationDetail::getId));
                                            return list1;
                                        }
                                )
                        ));
                grouped.forEach((k, v) -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("question", k);
                    map.put("answer", v);

                    ConsulationDetail consulationDetail = v.stream().max(Comparator.comparing(ConsulationDetail::getId)).get();

                    map.put("isPass", consulationDetail.getIsPass());
                    map.put("isSecondAnswer", consulationDetail.getIsSecondAnswer());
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

        Map<String, List<ConsulationDetail>> listMap = consulationDetails.stream()
                .collect(Collectors.groupingBy(
                        ConsulationDetail::getQuestion,
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list1 -> {
                                    list1.sort(Comparator.comparing(ConsulationDetail::getId));
                                    return list1;
                                }
                        )
                ))
                .entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getValue().get(0).getId()))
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
            String k = entry.getKey();
            List<ConsulationDetail> v = entry.getValue();

            Map<String, Object> map = new HashMap<>();
            map.put("问题" + i, k);

            for (int j = 1; j <= v.size(); j++) {
                map.put("回答" + j, v.get(j - 1).getAnswer());
                map.put("判定依据" + j, v.get(j - 1).getAdvice());

            }
            list.add(map);
        }


        return list;
    }


    public String generateConsulNo(String userCode) {
        userCode = StringUtils.defaultIfBlank(userCode, "DIFY").trim();
        log.info("生成咨询编号开始: userCode={}", userCode);
        // 1. 确保该用户的序号记录存在（首次咨询时初始化）
        consulNoSeqMapper.initSeqIfNotExists(userCode);

        // 2. 递增序号
        consulNoSeqMapper.incrementSeq(userCode);

        // 3. 获取最新序号
        Integer seq = consulNoSeqMapper.getSeqValue(userCode);
        if (seq == null) {
            throw new RuntimeException("Failed to generate consultation number for user: " + userCode);
        }

        // 4. 格式化：用户编号最多取前5位，不补空格；后接3位序号（001起）。
        String userCodePrefix = userCode.length() > 5 ? userCode.substring(0, 5) : userCode;
        String consulNo = String.format("%s%03d", userCodePrefix, seq);
        log.info("生成咨询编号完成: userCode={}, seq={}, consulNo={}", userCode, seq, consulNo);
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
                throw new IllegalArgumentException("chatSessionId 不能为空，Dify 咨询必须关联业务系统用户");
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
            throw new IllegalArgumentException("chatSessionId 无效或已过期，无法关联业务系统用户");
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
        if (StringUtils.isNotBlank(consulation.getConversationId()) && !hasOwnerSnapshot(consulation)) {
            log.warn("chatSessionId 对应的业务用户信息不完整: chatSession={}, consulation={}",
                    chatSession, consulation);
            throw new IllegalArgumentException("chatSessionId 对应的业务用户信息不完整，无法创建 Dify 咨询");
        }
        log.info("通过 Dify 会话补全咨询用户信息完成: chatSession={}, consulation={}", chatSession, consulation);
    }

    private boolean hasOwnerSnapshot(Consulation consulation) {
        return StringUtils.isNotBlank(consulation.getUserCode())
                || StringUtils.isNotBlank(consulation.getUserName())
                || StringUtils.isNotBlank(consulation.getUserPhone())
                || StringUtils.isNotBlank(consulation.getUserEmail());
    }

    private Consulation fillConsulDetailFromDifyPayload(ConsulationDetail detail) {
        if (detail == null) {
            log.warn("解析 Dify 明细失败，detail 为空");
            return null;
        }
        log.info("解析 Dify 明细开始: conversationId={}, userId={}, rawReportRecord={}, rawState={}, rawDecision={}, rawReasoningSummary={}",
                detail.getConversationId(), detail.getUserId(), detail.getReportRecord(), detail.getState(),
                detail.getDecision(), detail.getReasoningSummary());
        Consulation consulation = resolveConsulNoByConversationId(detail);
        normalizeDifyUserId(detail, consulation);

        JsonNode reportRecord = readJson(detail.getReportRecord());
        JsonNode state = readJson(detail.getState());
        JsonNode decision = readJson(detail.getDecision());
        JsonNode reasoningSummary = firstNode(nodePath(reportRecord, "reasoning_summary"), readJson(detail.getReasoningSummary()));

        String questionCode = firstNonBlank(
                detail.getQuestionCode(),
                textField(reportRecord, "question_code", "question_no"),
                detail.getCurrentQ(),
                textField(state, "current_q", "currentQ"));
        if (StringUtils.isNotBlank(questionCode)) {
            detail.setQuestionCode(questionCode);
        }

        String currentQ = firstNonBlank(detail.getCurrentQ(), textField(state, "current_q", "currentQ"));
        if (StringUtils.isNotBlank(currentQ)) {
            detail.setCurrentQ(currentQ);
        }

        Integer turnNo = firstInteger(detail.getTurnNo(), intPath(reportRecord, "turn_no"), intPath(state, "turn_no"));
        if (turnNo != null) {
            detail.setTurnNo(turnNo);
        }

        String flowStatus = firstNonBlank(detail.getFlowStatus(), textField(state, "flow_status", "flowStatus"));
        if (StringUtils.isNotBlank(flowStatus)) {
            detail.setFlowStatus(flowStatus);
        }

        if (StringUtils.isBlank(detail.getCustomerMessageSummary())) {
            detail.setCustomerMessageSummary(textField(reportRecord, "customer_message_summary", "customerMessageSummary"));
        }

        String answerStatus = firstNonBlank(
                detail.getAnswerStatus(),
                textField(reportRecord, "answer_status", "answerStatus"),
                textField(reasoningSummary, "answer_status", "answerStatus"),
                textField(decision, "answer_status", "answerStatus"));
        if (StringUtils.isNotBlank(answerStatus)) {
            detail.setAnswerStatus(answerStatus);
        }

        if (StringUtils.isBlank(detail.getProcessingType())) {
            detail.setProcessingType(firstNonBlank(
                    textField(reportRecord, "processing_type", "processingType"),
                    textField(reasoningSummary, "processing_type", "processingType"),
                    textField(decision, "processing_type", "processingType")));
        }

        if (StringUtils.isBlank(detail.getNextAction())) {
            detail.setNextAction(firstNonBlank(
                    textField(reportRecord, "next_action", "nextAction"),
                    textField(reasoningSummary, "next_action", "nextAction"),
                    textField(decision, "next_action", "nextAction")));
        }

        if (StringUtils.isBlank(detail.getExtractedInformation())) {
            detail.setExtractedInformation(toJson(nodePath(reportRecord, "extracted_information")));
        }
        if (StringUtils.isBlank(detail.getMilestoneSnapshot())) {
            detail.setMilestoneSnapshot(toJson(nodePath(reportRecord, "milestone_snapshot")));
        }
        if (StringUtils.isBlank(detail.getReasoningSummary())) {
            detail.setReasoningSummary(toJson(reasoningSummary));
        }

        Integer retryCount = firstInteger(detail.getRetryCount(), intPath(reportRecord, "retry_count"), intPath(state, "retry_count"));
        if (retryCount != null) {
            detail.setRetryCount(retryCount);
        }

        if (StringUtils.isBlank(detail.getSkipped())) {
            detail.setSkipped(textField(reportRecord, "skipped"));
        }
        if (StringUtils.isBlank(detail.getSkipReason())) {
            detail.setSkipReason(textField(reportRecord, "skip_reason", "skipReason"));
        }
        if (StringUtils.isBlank(detail.getQuestion())) {
            detail.setQuestion(questionCode);
        }
        if (StringUtils.isBlank(detail.getAnswer())) {
            detail.setAnswer(detail.getCustomerMessage());
        }
        if (StringUtils.isBlank(detail.getAdvice())) {
            detail.setAdvice(toJson(reasoningSummary));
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
                        + "answerStatus={}, processingType={}, nextAction={}, customerMessage={}, customerReply={}, displayReply={}, detail={}",
                detail.getConsulNo(), detail.getConversationId(), detail.getQuestionCode(), detail.getCurrentQ(),
                detail.getTurnNo(), detail.getFlowStatus(), detail.getAnswerStatus(), detail.getProcessingType(),
                detail.getNextAction(), detail.getCustomerMessage(), detail.getCustomerReply(), detail.getDisplayReply(), detail);
        return consulation;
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
        if (StringUtils.isBlank(detail.getConversationId())) {
            log.warn("Dify 明细缺少 conversationId，无法反查咨询主表: detail={}", detail);
            return null;
        }
        log.info("根据 conversationId 反查咨询主表开始: conversationId={}", detail.getConversationId());
        Consulation existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getConversationId, detail.getConversationId())
                .eq(Consulation::getDr, 0)
                .last("limit 1"));
        if (existing != null && StringUtils.isNotBlank(existing.getConsulNo())) {
            detail.setConsulNo(existing.getConsulNo());
            log.info("根据 conversationId 反查咨询主表成功: conversationId={}, consulation={}",
                    detail.getConversationId(), existing);
        } else {
            log.warn("根据 conversationId 未找到咨询主表: conversationId={}, detail={}",
                    detail.getConversationId(), detail);
        }
        return existing;
    }

    private void syncConsulationProjectSnapshotFromDetail(ConsulationDetail detail, Consulation consulation) {
        if (detail == null || !"Q1".equalsIgnoreCase(StringUtils.trimToEmpty(detail.getQuestionCode()))) {
            log.info("跳过 Q1 项目信息同步: questionCode={}, detail={}",
                    detail == null ? null : detail.getQuestionCode(), detail);
            return;
        }

        Consulation existing = consulation;
        if (existing == null && StringUtils.isNotBlank(detail.getConsulNo())) {
            log.info("Q1 项目信息同步，按 consulNo 反查咨询主表: consulNo={}, detail={}", detail.getConsulNo(), detail);
            existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConsulNo, detail.getConsulNo())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
        }
        if (existing == null) {
            log.warn("Q1 项目信息同步失败，未找到咨询主表: detail={}", detail);
            return;
        }

        JsonNode state = readJson(detail.getState());
        JsonNode confirmedInformation = nodePath(state, "confirmed_information");
        JsonNode milestones = nodePath(state, "milestones");
        JsonNode extractedInformation = readJson(detail.getExtractedInformation());
        JsonNode milestoneSnapshot = readJson(detail.getMilestoneSnapshot());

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
            log.info("Q1 项目信息同步跳过，未解析到可回写字段: detail={}", detail);
            return;
        }

        int updateResult = consulationMapper.updateById(existing);
        log.info("Q1 项目信息同步完成: updateResult={}, consulation={}, detail={}",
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
        String customerReply = firstNonBlank(detail.getCustomerReply(), detail.getDisplayReply());
        if (StringUtils.isNotBlank(customerReply)) {
            consulation.setLastCustomerReply(customerReply);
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

    private JsonNode readJson(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.warn("Dify JSON 解析失败: json={}", json, e);
            return null;
        }
    }

    private String toJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Dify 明细 JSON 序列化失败", e);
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

}
