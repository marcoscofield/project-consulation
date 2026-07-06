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
        fillConsulationFromChatSession(consulation);
        if (StringUtils.isNotBlank(consulation.getConversationId())) {
            Consulation existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                    .eq(Consulation::getConversationId, consulation.getConversationId())
                    .eq(Consulation::getDr, 0)
                    .last("limit 1"));
            if (existing != null) {
                return existing.getConsulNo();
            }
        }
        fillConsulationDefaults(consulation);
        consulation.setConsulNo(generateConsulNo(consulation.getUserCode()));
        consulation.setConsulTime(TimeUntil.now());
        int result = consulationMapper.insert(consulation);
        return consulation.getConsulNo();
    }

    @Override
    public int insertConsulDetail(ConsulationDetail consulationDetail) {
        fillConsulDetailFromDifyPayload(consulationDetail);
        return consulationDetailMapper.insert(consulationDetail);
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
        return String.format("%s%03d", userCodePrefix, seq);
    }

    private void fillConsulationDefaults(Consulation consulation) {
        consulation.setUserCode(limit(StringUtils.defaultIfBlank(consulation.getUserCode(), "DIFY"), 32));
        consulation.setUserName(limit(StringUtils.defaultIfBlank(consulation.getUserName(), consulation.getUserCode()), 64));
        consulation.setCompanyName(limit(StringUtils.defaultIfBlank(consulation.getCompanyName(), "Dify问答"), 128));
        consulation.setConsulType(limit(StringUtils.defaultIfBlank(consulation.getConsulType(), "Dify问答"), 64));
        if (consulation.getDr() == null) {
            consulation.setDr(0);
        }
    }

    private void fillConsulationFromChatSession(Consulation consulation) {
        if (consulation == null) {
            return;
        }
        if (StringUtils.isBlank(consulation.getChatSessionId())) {
            if (StringUtils.isNotBlank(consulation.getConversationId()) && !hasOwnerSnapshot(consulation)) {
                throw new IllegalArgumentException("chatSessionId 不能为空，Dify 咨询必须关联业务系统用户");
            }
            return;
        }

        DifyChatSession chatSession = difyChatSessionService.getByChatSessionId(consulation.getChatSessionId());
        if (chatSession == null) {
            throw new IllegalArgumentException("chatSessionId 无效或已过期，无法关联业务系统用户");
        }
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
            throw new IllegalArgumentException("chatSessionId 对应的业务用户信息不完整，无法创建 Dify 咨询");
        }
    }

    private boolean hasOwnerSnapshot(Consulation consulation) {
        return StringUtils.isNotBlank(consulation.getUserCode())
                || StringUtils.isNotBlank(consulation.getUserName())
                || StringUtils.isNotBlank(consulation.getUserPhone())
                || StringUtils.isNotBlank(consulation.getUserEmail());
    }

    private void fillConsulDetailFromDifyPayload(ConsulationDetail detail) {
        if (detail == null) {
            return;
        }
        resolveConsulNoByConversationId(detail);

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
    }

    private void resolveConsulNoByConversationId(ConsulationDetail detail) {
        if (StringUtils.isBlank(detail.getConversationId())) {
            return;
        }
        Consulation existing = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getConversationId, detail.getConversationId())
                .eq(Consulation::getDr, 0)
                .last("limit 1"));
        if (existing != null && StringUtils.isNotBlank(existing.getConsulNo())) {
            detail.setConsulNo(existing.getConsulNo());
        }
    }

    private JsonNode readJson(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException ignored) {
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
