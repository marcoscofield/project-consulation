package com.project.consulation.service.impl;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ConsulationQuestion;
import com.project.consulation.domain.entity.ConsultReport;
import com.project.consulation.domain.entity.NotifyConfig;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ConsulationQuestionMapper;
import com.project.consulation.mapper.ConsultReportMapper;
import com.project.consulation.service.ConsultReportService;
import com.project.consulation.service.ConsultSummaryService;
import com.project.consulation.service.NotifyConfigService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @Author: ethan
 * @Description: 咨询总结与通过判断实现。按题总结：每道题（含多轮澄清回答）调用一次模型，
 *               产出该题汇总（中/英双语）、结论（通过/不通过）、判断依据（中/英双语），
 *               以及问题与客户回答的互译文本（question_en/answers_zh/answers_en，仅用于邮件渲染）；
 *               中文版总结回写到该题最后一轮明细行，原始问答记录不做任何改动。
 *               全部题目判定完成后，由各题结论推导咨询主表状态（任一不通过则未通过），
 *               并再调一次模型生成整体总结（中/英双语，中文版落库）。
 *               模型调用走 OpenAI 兼容 /chat/completions 协议，
 *               base-url/api-key/model 从 notify_config 配置读取。
 *               邮件通知发送两封：一封全中文、一封全英文，收件人相同；
 *               问题与客户回答列按邮件语言使用对应译文。
 * @Version: 1.3
 */
@Service
@Slf4j
public class ConsultSummaryServiceImpl implements ConsultSummaryService {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private static final String QUESTION_SYSTEM_PROMPT =
            "你是一个售前咨询质量评估助手。用户会给你一次客户咨询中的一个问题以及客户对该问题的全部回答"
            + "（可能包含多轮澄清，按时间顺序给出）。你的任务：\n"
            + "1. 输出该题回答汇总：中文版不超过200字，概括客户对该问题的回答要点与结论；"
            + "英文版为中文版内容的对应英文翻译；\n"
            + "2. 翻译问题与客户回答：question_en 为问题的完整英文翻译；"
            + "answers_zh 为全部客户回答的中文版（多轮回答保持原有轮次顺序，每轮一行，行间用换行符分隔，"
            + "不要添加序号、标签或任何额外文字）；answers_en 为全部客户回答的英文版，格式与 answers_zh 相同；\n"
            + "3. 判断该问题的回答是否通过。判定标准：\n"
            + "- 通过：客户回答与问题相关，且提供了对后续人工跟进有实质价值的信息。"
            + "对时间、数量、金额类细节，客户给出大致范围或量级（如\"2028年底投产\"\"明年上半年\"\"预算几千万\"）"
            + "即视为有效，不要求精确到具体月份、日期或数值；\n"
            + "- 不通过：仅限答非所问、敷衍应付（如\"不知道\"\"到时候再说\"）、明确拒绝提供，或回答与问题无关；\n"
            + "严格只输出一个 JSON 对象，不要输出任何其他内容或 markdown 代码块标记：\n"
            + "{\"summary_zh\":\"该题回答中文汇总\",\"summary_en\":\"English summary of the answer\","
            + "\"question_en\":\"English translation of the question\","
            + "\"answers_zh\":\"全部客户回答的中文版，每轮一行\",\"answers_en\":\"English version of all answers, one per line\","
            + "\"pass\":true或false,\"reason_zh\":\"中文判断依据，不超过100字\","
            + "\"reason_en\":\"English justification for the decision\"}";

    private static final String OVERALL_SYSTEM_PROMPT =
            "你是一个售前咨询总结助手。用户会给你一次客户咨询的完整问答记录。你的任务："
            + "输出整体总结：中文版不超过300字，概括客户的需求背景、关键信息与结论；"
            + "英文版为中文版内容的对应英文翻译。"
            + "严格只输出一个 JSON 对象，不要输出任何其他内容或 markdown 代码块标记：\n"
            + "{\"summary_zh\":\"中文整体总结\",\"summary_en\":\"English overall summary\"}";

    /** 邮件语言：中文。 */
    private static final String LANG_ZH = "zh";
    /** 邮件语言：英文。 */
    private static final String LANG_EN = "en";

    @Resource
    private ConsulationMapper consulationMapper;
    @Resource
    private ConsulationDetailMapper consulationDetailMapper;
    @Resource
    private ConsulationQuestionMapper consulationQuestionMapper;
    @Resource
    private NotifyConfigService notifyConfigService;
    @Resource
    private ConsultReportService consultReportService;
    @Resource
    private ConsultReportMapper consultReportMapper;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "consult-summary-worker");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void triggerSummarizeAsync(String consulNo) {
        if (StringUtils.isBlank(consulNo)) {
            return;
        }
        // 调用方处于未提交事务中时（如 insertConsulDetail），等事务提交后再执行，
        // 避免异步线程读取不到最后一条问答明细。
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    submit(consulNo);
                }
            });
            return;
        }
        submit(consulNo);
    }

    private void submit(String consulNo) {
        executor.submit(() -> {
            try {
                summarizeJudgeAndNotify(consulNo);
            } catch (Exception e) {
                log.error("咨询总结判定异步任务异常: consulNo={}", consulNo, e);
            }
        });
    }

    /** 一道题的判定结果（内存态）。中文版总结落库；英文版与问答译文仅用于邮件，不落库。 */
    private static class QuestionResult {
        String questionText;
        String questionEn;
        List<ConsulationDetail> rows;
        String summaryZh;
        String summaryEn;
        Boolean pass;
        String reasonZh;
        String reasonEn;
        String answersZh;
        String answersEn;
    }

    @Override
    public Map<String, String> defaultPrompts() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("questionPrompt", QUESTION_SYSTEM_PROMPT);
        defaults.put("overallPrompt", OVERALL_SYSTEM_PROMPT);
        return defaults;
    }

    private void summarizeJudgeAndNotify(String consulNo) {
        NotifyConfig config = notifyConfigService.getConfig();
        if (config == null || !Integer.valueOf(1).equals(config.getSummaryEnabled())) {
            log.info("咨询总结判定未启用或配置不存在，跳过: consulNo={}", consulNo);
            return;
        }
        if (StringUtils.isBlank(config.getModelBaseUrl()) || StringUtils.isBlank(config.getModelApiKey())
                || StringUtils.isBlank(config.getModelName())) {
            log.warn("咨询总结判定已启用但模型配置不完整，跳过: consulNo={}", consulNo);
            return;
        }

        Consulation consulation = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getConsulNo, consulNo)
                .eq(Consulation::getDr, 0)
                .last("limit 1"));
        if (consulation == null) {
            log.warn("咨询总结判定未找到咨询记录: consulNo={}", consulNo);
            return;
        }
        List<ConsulationDetail> details = consulationDetailMapper.selectList(new LambdaQueryWrapper<ConsulationDetail>()
                .eq(ConsulationDetail::getConsulNo, consulNo)
                .eq(ConsulationDetail::getDr, 0)
                .orderByAsc(ConsulationDetail::getId));
        if (details == null || details.isEmpty()) {
            log.warn("咨询总结判定未找到问答明细: consulNo={}", consulNo);
            return;
        }

        Map<String, String> questionTextByCode = queryQuestionTextMap(details);
        Map<String, List<ConsulationDetail>> groups = groupByQuestion(details);
        log.info("咨询总结判定开始: consulNo={}, detailCount={}, questionCount={}, model={}",
                consulNo, details.size(), groups.size(), config.getModelName());

        // 提示词支持在 notify_config 中配置覆盖，留空回退系统内置默认
        String questionPrompt = StringUtils.defaultIfBlank(config.getQuestionPrompt(), QUESTION_SYSTEM_PROMPT);
        String overallPrompt = StringUtils.defaultIfBlank(config.getOverallPrompt(), OVERALL_SYSTEM_PROMPT);

        // 1) 按题总结：每道题一次模型调用（双语总结 + 问答互译），中文版总结回写到该题最后一轮明细行
        List<QuestionResult> results = new ArrayList<>();
        int questionIndex = 0;
        for (Map.Entry<String, List<ConsulationDetail>> entry : groups.entrySet()) {
            questionIndex++;
            List<ConsulationDetail> rows = entry.getValue();
            QuestionResult qr = new QuestionResult();
            qr.rows = rows;
            qr.questionText = resolveQuestionText(rows.get(0), questionTextByCode);
            if (StringUtils.isBlank(qr.questionText)) {
                qr.questionText = entry.getKey();
            }

            JSONObject judgement = callModel(config, questionPrompt,
                    buildQuestionUserPrompt(consulation, qr.questionText, rows));
            if (judgement == null) {
                log.error("按题总结模型调用失败: consulNo={}, questionIndex={}", consulNo, questionIndex);
                results.add(qr);
                continue;
            }
            // 兼容旧格式字段（summary/reason）：en 缺失时回退 zh，保证英文邮件不为空
            qr.summaryZh = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    judgement.getString("summary_zh"), judgement.getString("summary")));
            qr.summaryEn = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    judgement.getString("summary_en"), qr.summaryZh));
            qr.pass = judgement.getBoolean("pass");
            qr.reasonZh = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    judgement.getString("reason_zh"), judgement.getString("reason")));
            qr.reasonEn = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    judgement.getString("reason_en"), qr.reasonZh));
            // 问答互译（仅用于邮件）：缺失时留空，邮件渲染回退为原文
            qr.questionEn = StringUtils.trimToEmpty(judgement.getString("question_en"));
            qr.answersZh = StringUtils.trimToEmpty(judgement.getString("answers_zh"));
            qr.answersEn = StringUtils.trimToEmpty(judgement.getString("answers_en"));
            log.info("按题总结模型返回: consulNo={}, questionIndex={}, pass={}, reason={}",
                    consulNo, questionIndex, qr.pass, qr.reasonZh);

            ConsulationDetail lastRow = rows.get(rows.size() - 1);
            lastRow.setAiSummary(qr.summaryZh);
            lastRow.setAiPass(qr.pass == null ? null : (qr.pass ? "通过" : "不通过"));
            lastRow.setAiReason(qr.reasonZh);
            consulationDetailMapper.updateById(lastRow);
            results.add(qr);
        }

        // 2) 整体总结：基于完整问答记录再调一次模型（双语输出，中文版落库；失败则保留原值，不影响状态推导）
        String overallSummaryZh = null;
        String overallSummaryEn = null;
        JSONObject overall = callModel(config, overallPrompt, buildTranscriptPrompt(consulation, results));
        if (overall != null) {
            overallSummaryZh = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    overall.getString("summary_zh"), overall.getString("summary")));
            overallSummaryEn = StringUtils.trimToEmpty(StringUtils.defaultIfBlank(
                    overall.getString("summary_en"), overallSummaryZh));
            if (StringUtils.isNotBlank(overallSummaryZh)) {
                consulation.setSummary(overallSummaryZh);
            }
        }

        // 3) 主表状态由各题结论推导：全部题都有结论时才更新，任一不通过则整体未通过
        boolean allJudged = !results.isEmpty() && results.stream().allMatch(r -> r.pass != null);
        if (allJudged) {
            boolean anyFail = results.stream().anyMatch(r -> Boolean.FALSE.equals(r.pass));
            consulation.setConsulStatus(anyFail ? ConsulStatusEnum.NOT_PASS.getValue() : ConsulStatusEnum.PASS.getValue());
        } else {
            log.warn("存在未判定的题目，主表状态保持填报完成: consulNo={}", consulNo);
        }
        consulationMapper.updateById(consulation);
        log.info("咨询总结判定已回写: consulNo={}, status={}, summaryWritten={}",
                consulNo, consulation.getConsulStatus(), StringUtils.isNotBlank(consulation.getSummary()));

        // 3.5) 生成客户项目交接报告（中英双语自包含 HTML，供邮件链接与附件、console 报告页复用）；
        //      报告生成失败仅降级（邮件不含报告区块与附件），不影响已回写的判定结果
        ConsultReport consultReport = null;
        try {
            consultReport = consultReportService.generateReport(consulNo);
        } catch (Exception e) {
            log.error("交接报告生成失败，邮件将不包含报告链接与附件: consulNo={}", consulNo, e);
        }

        // 4) 邮件通知（失败不影响已回写结果）：发送两封，一封全中文、一封全英文
        sendReportReadyMails(consulNo);
    }

    /**
     * 报告就绪邮件：咨询完成判定后、或报告重新生成成功后，按 notify_config 发送中英文两封通知邮件。
     * 通过/未通过结论取自主表 consul_status；报告缺失时邮件降级为不含报告区块与附件的简短通知。
     * 任一语言发送成功即返回 true；邮件未启用、配置缺失或记录不存在时返回 false。
     */
    @Override
    public boolean sendReportReadyMails(String consulNo) {
        NotifyConfig config = notifyConfigService.getConfig();
        if (config == null || !Integer.valueOf(1).equals(config.getMailEnabled())) {
            log.info("咨询完成邮件通知未启用或配置不存在，跳过发送: consulNo={}", consulNo);
            return false;
        }
        List<String> receivers;
        try {
            receivers = notifyConfigService.parseReceivers(config);
        } catch (Exception e) {
            log.error("咨询完成邮件收件人解析失败: consulNo={}", consulNo, e);
            return false;
        }
        if (receivers == null || receivers.isEmpty()) {
            log.warn("咨询完成邮件通知已启用但收件人为空，跳过发送: consulNo={}", consulNo);
            return false;
        }
        Consulation consulation = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getConsulNo, consulNo)
                .eq(Consulation::getDr, 0)
                .last("limit 1"));
        if (consulation == null) {
            log.warn("咨询完成邮件未找到咨询记录，跳过发送: consulNo={}", consulNo);
            return false;
        }
        ConsultReport consultReport = consultReportMapper.selectOne(new LambdaQueryWrapper<ConsultReport>()
                .eq(ConsultReport::getConsulNo, consulNo)
                .eq(ConsultReport::getDr, 0)
                .last("limit 1"));
        Boolean overallPass = null;
        if (ConsulStatusEnum.PASS.getValue().equals(consulation.getConsulStatus())) {
            overallPass = Boolean.TRUE;
        } else if (ConsulStatusEnum.NOT_PASS.getValue().equals(consulation.getConsulStatus())) {
            overallPass = Boolean.FALSE;
        }
        String company = StringUtils.defaultString(consulation.getCompanyName(), "未知公司");
        boolean sent = false;

        try {
            String subject = "【咨询完成】" + company + " - "
                    + (Boolean.TRUE.equals(overallPass) ? "通过" : Boolean.FALSE.equals(overallPass) ? "未通过" : "未判定");
            // 邮件正文仅保留报告链接与附件说明（旧版「咨询完成通知」整版内容已按要求移除）
            String html = consultReport != null
                    ? buildReportBanner(consultReportService.buildAbsoluteUrl(consulNo, LANG_ZH), LANG_ZH)
                    : buildFallbackNotice(consulation, overallPass, LANG_ZH);
            notifyConfigService.sendMail(config, receivers, subject, html,
                    consultReport == null ? null : company + "-客户项目交接报告.html",
                    consultReport == null ? null : consultReport.getHtmlZh().getBytes(StandardCharsets.UTF_8));
            log.info("咨询完成中文邮件已发送: consulNo={}, withReport={}", consulNo, consultReport != null);
            sent = true;
        } catch (Exception e) {
            log.error("咨询完成中文邮件发送失败: consulNo={}", consulNo, e);
        }
        try {
            // 英文邮件严格全英文：主题使用咨询单号，不带中文公司名
            String subject = "[Consultation Completed] " + consulNo + " - "
                    + (Boolean.TRUE.equals(overallPass) ? "Pass" : Boolean.FALSE.equals(overallPass) ? "Fail" : "Not Evaluated");
            String html = consultReport != null
                    ? buildReportBanner(consultReportService.buildAbsoluteUrl(consulNo, LANG_EN), LANG_EN)
                    : buildFallbackNotice(consulation, overallPass, LANG_EN);
            notifyConfigService.sendMail(config, receivers, subject, html,
                    consultReport == null ? null : "Project-Handover-Report-" + consulNo + ".html",
                    consultReport == null ? null : consultReport.getHtmlEn().getBytes(StandardCharsets.UTF_8));
            log.info("咨询完成英文邮件已发送: consulNo={}, withReport={}", consulNo, consultReport != null);
            sent = true;
        } catch (Exception e) {
            log.error("咨询完成英文邮件发送失败: consulNo={}", consulNo, e);
        }
        return sent;
    }

    /** 与 console 详情接口一致的分组：优先 questionCode，其次问题文本，最后 turn/id。 */
    private Map<String, List<ConsulationDetail>> groupByQuestion(List<ConsulationDetail> details) {
        Map<String, List<ConsulationDetail>> grouped = new LinkedHashMap<>();
        details.stream().sorted(detailOrder()).forEach(d ->
                grouped.computeIfAbsent(questionGroupKey(d), k -> new ArrayList<>()).add(d));
        return grouped;
    }

    private Comparator<ConsulationDetail> detailOrder() {
        return Comparator.comparing(ConsulationDetail::getTurnNo,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ConsulationDetail::getId,
                        Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private String questionGroupKey(ConsulationDetail detail) {
        String code = cleanPayloadValue(detail.getQuestionCode());
        if (StringUtils.isNotBlank(code)) {
            return code.trim().toUpperCase(Locale.ROOT);
        }
        String question = cleanPayloadValue(detail.getQuestion());
        if (StringUtils.isNotBlank(question)) {
            return question;
        }
        return detail.getTurnNo() == null ? String.valueOf(detail.getId()) : "TURN_" + detail.getTurnNo();
    }

    private String cleanPayloadValue(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        if ("/".equals(trimmed) || "-".equals(trimmed) || "null".equalsIgnoreCase(trimmed)
                || (trimmed.startsWith("{{") && trimmed.endsWith("}}"))
                || trimmed.contains("llm.structured_output")) {
            return null;
        }
        return trimmed;
    }

    /** 单题提示词：咨询背景 + 该题问题 + 该题全部回答（按轮次）。 */
    private String buildQuestionUserPrompt(Consulation consulation, String questionText, List<ConsulationDetail> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("【咨询背景】公司：").append(StringUtils.defaultString(consulation.getCompanyName(), "未知"));
        if (StringUtils.isNotBlank(consulation.getProjectName())) {
            sb.append("，项目：").append(consulation.getProjectName());
        }
        sb.append('\n');
        sb.append("【问题】").append(StringUtils.defaultIfBlank(questionText, "（未记录问题）")).append('\n');
        sb.append("【客户回答】\n");
        int index = 1;
        for (ConsulationDetail row : rows) {
            String answer = StringUtils.defaultIfBlank(row.getCustomerMessage(), row.getAnswer());
            sb.append("回答").append(index++).append("：")
                    .append(StringUtils.defaultIfBlank(answer, "（未作答）")).append('\n');
        }
        return sb.toString();
    }

    /** 整体总结提示词：咨询基本信息 + 按题分组的完整问答记录。 */
    private String buildTranscriptPrompt(Consulation consulation, List<QuestionResult> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("【咨询基本信息】\n");
        sb.append("公司：").append(StringUtils.defaultString(consulation.getCompanyName(), "未知")).append('\n');
        sb.append("联系人：").append(StringUtils.defaultString(consulation.getUserName(), "未知")).append('\n');
        if (StringUtils.isNotBlank(consulation.getProjectName())) {
            sb.append("项目：").append(consulation.getProjectName()).append('\n');
        }
        sb.append("咨询类型：").append(StringUtils.defaultString(consulation.getConsulType(), "未知")).append('\n');
        sb.append("\n【完整问答记录】\n");
        int index = 1;
        for (QuestionResult qr : results) {
            sb.append("问题").append(index++).append("：")
                    .append(StringUtils.defaultIfBlank(qr.questionText, "（未记录问题）")).append('\n');
            int answerIndex = 1;
            for (ConsulationDetail row : qr.rows) {
                String answer = StringUtils.defaultIfBlank(row.getCustomerMessage(), row.getAnswer());
                sb.append("客户回答").append(answerIndex++).append("：")
                        .append(StringUtils.defaultIfBlank(answer, "（未作答）")).append('\n');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private String resolveQuestionText(ConsulationDetail detail, Map<String, String> questionTextByCode) {
        if (StringUtils.isNotBlank(detail.getQuestion())) {
            return detail.getQuestion();
        }
        String code = cleanPayloadValue(detail.getQuestionCode());
        if (StringUtils.isNotBlank(code)) {
            return questionTextByCode.get(code.trim().toUpperCase(Locale.ROOT));
        }
        return null;
    }

    private Map<String, String> queryQuestionTextMap(List<ConsulationDetail> details) {
        List<String> codes = details.stream()
                .map(d -> {
                    String code = cleanPayloadValue(d.getQuestionCode());
                    return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
                })
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (codes.isEmpty()) {
            return new LinkedHashMap<>();
        }
        List<ConsulationQuestion> questions = consulationQuestionMapper.selectList(
                new LambdaQueryWrapper<ConsulationQuestion>()
                        .in(ConsulationQuestion::getQuestionCode, codes)
                        .eq(ConsulationQuestion::getStatus, "ACTIVE")
                        .eq(ConsulationQuestion::getDr, 0));
        if (questions == null || questions.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (ConsulationQuestion question : questions) {
            if (StringUtils.isNotBlank(question.getQuestionCode()) && StringUtils.isNotBlank(question.getQuestionText())) {
                map.put(question.getQuestionCode().trim().toUpperCase(Locale.ROOT), question.getQuestionText());
            }
        }
        return map;
    }

    /** 调用 OpenAI 兼容端点，返回解析后的 JSON；失败返回 null。带 response_format 不支持时的降级重试。 */
    private JSONObject callModel(NotifyConfig config, String systemPrompt, String userPrompt) {
        String url = StringUtils.removeEnd(config.getModelBaseUrl().trim(), "/") + "/chat/completions";
        String content = requestOnce(config, url, systemPrompt, userPrompt, true);
        if (content == null) {
            log.info("带 response_format 调用失败，降级重试: url={}", url);
            content = requestOnce(config, url, systemPrompt, userPrompt, false);
        }
        if (StringUtils.isBlank(content)) {
            return null;
        }
        String text = content.trim()
                .replaceAll("^(?:```(?:json)?\\s*)", "")
                .replaceAll("\\s*```$", "");
        try {
            return JSONObject.parseObject(text);
        } catch (Exception e) {
            log.error("模型返回内容不是合法 JSON: content={}", content, e);
            return null;
        }
    }

    /** 发起一次 /chat/completions 请求，返回 message.content 原始文本；失败返回 null。 */
    private String requestOnce(NotifyConfig config, String url, String systemPrompt, String userPrompt, boolean withJsonFormat) {
        try {
            JSONObject body = new JSONObject();
            body.put("model", config.getModelName());
            // 不传 temperature：gpt-5 系等推理模型仅支持默认值 1，显式传 0.2 会被端点 400 拒绝
            JSONArray messages = new JSONArray();
            messages.add(new JSONObject().fluentPut("role", "system").fluentPut("content", systemPrompt));
            messages.add(new JSONObject().fluentPut("role", "user").fluentPut("content", userPrompt));
            body.put("messages", messages);
            if (withJsonFormat) {
                body.put("response_format", new JSONObject().fluentPut("type", "json_object"));
            }

            Request request = new Request.Builder()
                    .url(url)
                    .post(RequestBody.create(body.toJSONString(), JSON_MEDIA_TYPE))
                    .addHeader("Authorization", "Bearer " + config.getModelApiKey())
                    .addHeader("Content-Type", "application/json")
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = response.body() == null ? "" : response.body().string();
                if (!response.isSuccessful()) {
                    log.error("模型端点返回错误: code={}, body={}", response.code(),
                            StringUtils.abbreviate(responseBody, 500));
                    return null;
                }
                JSONObject json = JSONObject.parseObject(responseBody);
                JSONArray choices = json.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    log.error("模型返回无 choices: body={}", StringUtils.abbreviate(responseBody, 500));
                    return null;
                }
                JSONObject message = choices.getJSONObject(0).getJSONObject("message");
                return message == null ? null : message.getString("content");
            }
        } catch (Exception e) {
            log.error("调用模型端点异常: url={}", url, e);
            return null;
        }
    }

    /** 邮件顶部报告区块：完整交接报告链接（签名免登录）+ 附件说明。 */
    private String buildReportBanner(String reportUrl, String lang) {
        boolean en = LANG_EN.equals(lang);
        return "<div style='padding:14px 18px;margin-bottom:16px;background:#f2f6f2;border-left:4px solid #1c6954;'>"
                + "<b>" + (en ? "Full Handover Report" : "完整交接报告") + "</b><br/>"
                + "<a href='" + reportUrl + "' style='color:#1c6954;font-weight:bold;'>" + reportUrl + "</a><br/>"
                + "<span style='color:#687773;font-size:12px'>"
                + (en ? "The report HTML is also attached (offline viewing / print to PDF). The link is valid for 30 days."
                        : "报告 HTML 已作为附件（可离线查看、打印保存 PDF）；链接 30 天内有效。")
                + "</span></div>";
    }

    /** 报告生成失败时的降级邮件正文（简短通知，不再保留旧版完整版式）。 */
    private String buildFallbackNotice(Consulation consulation, Boolean overallPass, String lang) {
        boolean en = LANG_EN.equals(lang);
        String statusText = Boolean.TRUE.equals(overallPass) ? (en ? "Pass" : "通过")
                : Boolean.FALSE.equals(overallPass) ? (en ? "Fail" : "未通过") : (en ? "Not Evaluated" : "未判定");
        return "<div style='font-family:sans-serif;padding:16px'>"
                + "<h3>" + (en ? "Consultation Completed" : "咨询完成通知") + "</h3>"
                + "<p>" + (en ? "Consultation No: " : "公司：")
                + escapeHtml(en ? consulation.getConsulNo() : consulation.getCompanyName()) + "<br/>"
                + (en ? "Result: " : "判定结果：") + statusText + "<br/>"
                + (en ? "The handover report could not be generated. Please open the admin console and regenerate it."
                        : "交接报告生成失败，请登录管理后台对该咨询单点击「重新生成」。")
                + "</p></div>";
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br/>");
    }

}
