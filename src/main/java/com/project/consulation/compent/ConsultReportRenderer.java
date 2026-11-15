package com.project.consulation.compent;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * @Author: ethan
 * @Description: 交接报告 HTML 渲染器。将结构化报告 JSON + 问答明细渲染为自包含 HTML
 *               （模板 templates/consult-report-shell.html，样式与客户提供的样例一致），
 *               支持中英双语；引用编号（Qn-m / Fn）在此校验映射，找不到对应轮次/异常的引用直接剔除，
 *               防止模型编造证据链。
 * @Version: 1.0
 */
@Component
@Slf4j
public class ConsultReportRenderer {

    /** 主题分组上下文：Q 编号 + 该组全部轮次 + 每轮全局锚点序号。 */
    public static class QuestionGroup {
        public int qIndex;
        /** 问题字典编号（Q1/Q3…，与 consulation_question 一致；跳问时保持原编号不重排）。 */
        public String questionCode;
        /** 主题概括（组标题，例如“客户与项目基本信息”）。 */
        public String questionTitle;
        public String questionText;
        public List<ConsulationDetail> rows;
        public List<Integer> turnSeqs;

        /** 报告展示编号：字典编号是 Q+数字 时沿用，否则回退为连续序号 Q{qIndex}。 */
        public String displayCode() {
            return questionCode != null && questionCode.matches("Q\\d+") ? questionCode : "Q" + qIndex;
        }
    }

    private static final String LANG_ZH = "zh";
    private static final String PLACEHOLDER_THINKING_ZH = "本轮思考正文尚未取得，待补充。";
    private static final String PLACEHOLDER_THINKING_EN = "Thinking record not available for this turn.";

    private String shellTemplate;

    @PostConstruct
    public void loadTemplate() throws Exception {
        ClassPathResource resource = new ClassPathResource("templates/consult-report-shell.html");
        try (InputStream in = resource.getInputStream()) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            shellTemplate = new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** 渲染单语言完整报告 HTML。lang=zh/en。 */
    public String render(Consulation consulation, List<QuestionGroup> groups, JSONObject report, String lang) {
        boolean zh = LANG_ZH.equals(lang);
        String title = escapeHtml(companyDisplay(consulation, report, zh))
                + (zh ? "｜客户项目交接报告" : " | Project Handover Report");
        return shellTemplate
                .replace("{{HTML_LANG}}", zh ? "zh-CN" : "en")
                .replace("{{TITLE}}", title)
                .replace("{{HEADER}}", buildHeader(consulation, groups, report, zh))
                .replace("{{NAV}}", buildNav(zh))
                .replace("{{SECTIONS}}", buildSections(consulation, groups, report, zh))
                .replace("{{TRANSCRIPT}}", buildTranscript(consulation, groups, report, zh))
                .replace("{{REF_TOOLTIP}}", zh ? "查看关联信息" : "View reference");
    }

    // ---------------------------------------------------- header / nav

    /** 公司显示名：英文版优先取模型翻译 company_en，缺失回退原文（残留由生成侧 CJK 检测告警）。 */
    private String companyDisplay(Consulation consulation, JSONObject report, boolean zh) {
        String original = StringUtils.defaultString(consulation.getCompanyName(), zh ? "未知公司" : "Unknown Company");
        if (zh) {
            return original;
        }
        return StringUtils.defaultIfBlank(report.getString("company_en"), original);
    }

    /** 咨询状态徽章文案：中文版直接展示库中中文状态，英文版映射翻译。 */
    private String statusLabel(String status, boolean zh) {
        if (StringUtils.isBlank(status)) {
            return zh ? "进行中" : "In Progress";
        }
        if (zh) {
            return status;
        }
        switch (status) {
            case "通过":
                return "Passed";
            case "未通过":
                return "Not Passed";
            case "放弃填写":
                return "Abandoned";
            case "填写完毕":
                return "Completed";
            default:
                return "In Progress";
        }
    }

    /** 沟通关注事项是否已解决：用于状态徽章配色（已解决=绿色，待处理=琥珀色）。 */
    private boolean isResolvedStatus(String status, String statusEn) {
        return StringUtils.contains(status, "已解决") || StringUtils.contains(status, "已澄清")
                || "resolved".equalsIgnoreCase(StringUtils.trimToEmpty(statusEn));
    }

    private String statusBadgeClass(String status) {
        if (StringUtils.isBlank(status)) {
            return "status-running";
        }
        switch (status) {
            case "通过":
                return "status-pass";
            case "未通过":
                return "status-fail";
            case "放弃填写":
                return "status-giveup";
            case "填写完毕":
                return "status-done";
            default:
                return "status-running";
        }
    }

    /** 项目显示名：中文版优先取模型翻译 project_zh，英文版优先取 project_en。 */
    private String projectDisplay(Consulation consulation, JSONObject report, boolean zh) {
        String original = consulation.getProjectName();
        if (StringUtils.isBlank(original)) {
            return original;
        }
        if (zh) {
            return StringUtils.defaultIfBlank(report.getString("project_zh"), original);
        }
        return StringUtils.defaultIfBlank(report.getString("project_en"), original);
    }

    private String buildHeader(Consulation consulation, List<QuestionGroup> groups, JSONObject report, boolean zh) {
        int turns = 0;
        for (QuestionGroup g : groups) {
            turns += g.rows.size();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<header><div class=\"eyebrow\">")
                .append(zh ? "客户对接 AI 小助理 / 项目交接报告" : "Client Engagement AI Assistant / Project Handover Report")
                .append("</div><h1>")
                .append(escapeHtml(companyDisplay(consulation, report, zh)));
        String projectName = projectDisplay(consulation, report, zh);
        if (StringUtils.isNotBlank(projectName)) {
            sb.append("<br>").append(escapeHtml(projectName));
        }
        sb.append("</h1><p>")
                .append(zh ? "项目事实 · 关注事项 · 跟进行动 · 对话原文"
                        : "Project Facts · Focus Items · Follow-up Actions · Transcript")
                .append("</p><div class=\"meta\">");
        // 报告状态徽章（与咨询管理列表状态一致）：通过/未通过/进行中/放弃填写/填写完毕
        sb.append("<span class=\"status-badge ").append(statusBadgeClass(consulation.getConsulStatus())).append("\">")
                .append(zh ? "状态：" : "Status: ").append(statusLabel(consulation.getConsulStatus(), zh)).append("</span>");
        sb.append("<span>").append(zh ? "沟通日期 " : "Communication ").append(formatDate(consulation.getConsulTime())).append("</span>");
        sb.append("<span>").append(groups.size()).append(zh ? " 个主题 · " : " topics · ")
                .append(turns).append(zh ? " 轮沟通" : " turns").append("</span>");
        sb.append("<span>").append(zh ? "报告更新 " : "Updated ").append(formatDate(now())).append("</span>");
        sb.append("</div></header>");
        return sb.toString();
    }

    private String buildNav(boolean zh) {
        StringBuilder sb = new StringBuilder("<nav>");
        navItem(sb, "#overview", zh ? "项目摘要" : "Overview");
        navItem(sb, "#exceptions", zh ? "沟通关注事项" : "Focus Items");
        navItem(sb, "#facts", zh ? "项目信息" : "Project Facts");
        navItem(sb, "#schedule", zh ? "时间计划" : "Timeline");
        navItem(sb, "#followup", zh ? "人工跟进" : "Follow-up");
        navItem(sb, "#transcript", zh ? "对话原文" : "Transcript");
        return sb.append("</nav>").toString();
    }

    private void navItem(StringBuilder sb, String href, String label) {
        sb.append("<a href=\"").append(href).append("\">").append(label).append("</a>");
    }

    // ---------------------------------------------------- sections

    private String buildSections(Consulation consulation, List<QuestionGroup> groups, JSONObject report, boolean zh) {
        StringBuilder sb = new StringBuilder();
        // 01 项目摘要
        sb.append("<section id=\"overview\"><h2>").append(zh ? "01 项目摘要" : "01 Project Overview").append("</h2>");
        JSONArray overview = report.getJSONArray(zh ? "overview_zh" : "overview_en");
        if (overview != null) {
            for (int i = 0; i < overview.size(); i++) {
                sb.append("<p class=\"summary\">").append(escapeHtml(overview.getString(i))).append("</p>");
            }
        }
        sb.append("</section>");

        // 02 沟通关注事项
        sb.append("<section id=\"exceptions\"><h2>").append(zh ? "02 沟通关注事项" : "02 Communication Focus Items").append("</h2>");
        JSONArray exceptions = report.getJSONArray("exceptions");
        if (exceptions != null) {
            for (int i = 0; i < exceptions.size(); i++) {
                JSONObject item = exceptions.getJSONObject(i);
                int no = i + 1;
                sb.append("<article class=\"finding\" id=\"finding-").append(no).append("\">");
                sb.append("<div class=\"finding-top\"><span class=\"status")
                        .append(isResolvedStatus(item.getString("status"), item.getString("status_en")) ? " resolved" : "")
                        .append("\">")
                        .append(escapeHtml(item.getString(zh ? "status" : "status_en")))
                        .append("</span><span class=\"finding-number\">").append(String.format("%02d", no)).append("</span></div>");
                sb.append("<h3>").append(escapeHtml(item.getString(zh ? "title_zh" : "title_en"))).append("</h3>");
                sb.append("<p>").append(escapeHtml(item.getString(zh ? "desc_zh" : "desc_en"))).append("</p>");
                appendRefs(sb, item.getJSONArray("refs"), groups, exceptions.size(), zh, false);
                sb.append("</article>");
            }
        }
        sb.append("</section>");

        // 03 项目信息
        sb.append("<section id=\"facts\"><h2>").append(zh ? "03 项目信息" : "03 Project Facts").append("</h2>");
        sb.append("<div class=\"table-wrap\"><table><thead><tr><th>").append(zh ? "项目" : "Item")
                .append("</th><th>").append(zh ? "当前记录" : "Current Record")
                .append("</th><th>").append(zh ? "原文依据" : "References").append("</th></tr></thead><tbody>");
        JSONArray facts = report.getJSONArray("facts");
        if (facts != null) {
            for (int i = 0; i < facts.size(); i++) {
                JSONObject item = facts.getJSONObject(i);
                sb.append("<tr><th>").append(escapeHtml(item.getString(zh ? "label_zh" : "label_en"))).append("</th><td>")
                        .append(escapeHtml(item.getString(zh ? "value_zh" : "value_en"))).append("</td><td>");
                appendRefs(sb, item.getJSONArray("refs"), groups, 0, zh, false);
                sb.append("</td></tr>");
            }
        }
        sb.append("</tbody></table></div></section>");

        // 04 时间计划
        sb.append("<section id=\"schedule\"><h2>").append(zh ? "04 关键时间计划" : "04 Key Timeline").append("</h2>");
        sb.append("<div class=\"table-wrap\"><table><thead><tr><th>").append(zh ? "节点" : "Milestone")
                .append("</th><th>").append(zh ? "时间及确定程度" : "Timing & Certainty")
                .append("</th><th>").append(zh ? "原文依据" : "References").append("</th></tr></thead><tbody>");
        JSONArray schedule = report.getJSONArray("schedule");
        if (schedule != null) {
            for (int i = 0; i < schedule.size(); i++) {
                JSONObject item = schedule.getJSONObject(i);
                sb.append("<tr><th>").append(escapeHtml(item.getString(zh ? "node_zh" : "node_en"))).append("</th><td>")
                        .append(escapeHtml(item.getString(zh ? "value_zh" : "value_en")));
                if (Boolean.TRUE.equals(item.getBoolean("inferred"))) {
                    sb.append(" <span class=\"tag infer\">").append(zh ? "AI推算" : "AI inferred").append("</span>");
                }
                sb.append("</td><td>");
                appendRefs(sb, item.getJSONArray("refs"), groups, 0, zh, false);
                sb.append("</td></tr>");
            }
        }
        sb.append("</tbody></table></div></section>");

        // 05 人工跟进
        sb.append("<section id=\"followup\"><h2>").append(zh ? "05 人工跟进事项" : "05 Follow-up Actions").append("</h2>");
        sb.append("<div class=\"table-wrap\"><table><thead><tr><th>").append(zh ? "跟进事项" : "Item")
                .append("</th><th>").append(zh ? "下一步行动" : "Next Action")
                .append("</th><th>").append(zh ? "对应信息" : "Related").append("</th></tr></thead><tbody>");
        JSONArray followups = report.getJSONArray("followups");
        if (followups != null) {
            for (int i = 0; i < followups.size(); i++) {
                JSONObject item = followups.getJSONObject(i);
                sb.append("<tr><th>").append(escapeHtml(item.getString(zh ? "item_zh" : "item_en"))).append("</th><td>")
                        .append(escapeHtml(item.getString(zh ? "action_zh" : "action_en"))).append("</td><td>");
                appendRefs(sb, item.getJSONArray("refs"), groups, exceptions == null ? 0 : exceptions.size(), zh, true);
                sb.append("</td></tr>");
            }
        }
        sb.append("</tbody></table></div></section>");
        return sb.toString();
    }

    // ---------------------------------------------------- transcript

    private static final String TRANSLATION_MISSING_EN =
            "(English translation unavailable. Please refer to the Chinese report for the original text.)";

    private String buildTranscript(Consulation consulation, List<QuestionGroup> groups, JSONObject report, boolean zh) {
        // 翻译映射：轮次 Qn-m → 提问/回复/思考译文；主题 Qn → 标题英文。
        // 英文版用 transcript_en/groups_en；中文版用 transcript_zh（仅英文/混合会话生成，缺省时回退原文）。
        java.util.Map<String, JSONObject> translationByRef = new java.util.HashMap<>();
        java.util.Map<String, String> groupTitleEn = new java.util.HashMap<>();
        String qField = zh ? "question_zh" : "question_en";
        String aField = zh ? "answer_zh" : "answer_en";
        String tField = zh ? "thinking_zh" : "thinking_en";
        com.alibaba.fastjson.JSONArray turns = report.getJSONArray(zh ? "transcript_zh" : "transcript_en");
        if (turns != null) {
            for (int i = 0; i < turns.size(); i++) {
                JSONObject t = turns.getJSONObject(i);
                if (StringUtils.isNotBlank(t.getString("ref"))) {
                    translationByRef.put(t.getString("ref").trim().toUpperCase(Locale.ROOT), t);
                }
            }
        }
        if (!zh) {
            com.alibaba.fastjson.JSONArray groupsEn = report.getJSONArray("groups_en");
            if (groupsEn != null) {
                for (int i = 0; i < groupsEn.size(); i++) {
                    JSONObject g = groupsEn.getJSONObject(i);
                    if (StringUtils.isNotBlank(g.getString("ref"))) {
                        groupTitleEn.put(g.getString("ref").trim().toUpperCase(Locale.ROOT), g.getString("title_en"));
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<section id=\"transcript\"><div class=\"toolbar\"><h2>").append(zh ? "06 对话原文" : "06 Transcript")
                .append("</h2><button onclick=\"window.print()\">").append(zh ? "打印 / 保存 PDF" : "Print / Save PDF").append("</button></div>");
        sb.append("<p class=\"muted\">").append(zh ? "对话 ID：" : "Conversation ID: ")
                .append("<span class=\"id\">").append(escapeHtml(StringUtils.defaultString(consulation.getConversationId(), "-")))
                .append("</span></p>");
        // 提问/回复配对修正：consulation_detail 每行存的是「客户本轮回复 + AI 对本轮的回应」，
        // 即行 N 的 customer_reply 实际是「下一轮」的提问。展示时提问整体下移一轮：
        // 第 1 轮 AI 提问 = 会话开场白（opening_statement），行 N 的 AI 提问 = 行 N-1 的 customer_reply，
        // 末行的 customer_reply 作为对话结束语单独追加。
        String prevReply = StringUtils.defaultString(consulation.getOpeningStatement(), "");
        String closingReply = null;
        for (int gi = 0; gi < groups.size(); gi++) {
            QuestionGroup g = groups.get(gi);
            boolean lastGroup = gi == groups.size() - 1;
            sb.append("<div class=\"question-group\" id=\"q").append(g.qIndex).append("\">");
            String groupTitle;
            if (zh) {
                groupTitle = g.displayCode() + " · "
                        + StringUtils.defaultIfBlank(StringUtils.defaultIfBlank(g.questionTitle, g.questionText), "（未记录问题）");
            } else {
                String titleEn = groupTitleEn.get(g.displayCode());
                groupTitle = StringUtils.isNotBlank(titleEn) ? g.displayCode() + " · " + titleEn : g.displayCode();
            }
            sb.append("<h3 class=\"question-title\">").append(escapeHtml(groupTitle)).append("</h3>");
            for (int i = 0; i < g.rows.size(); i++) {
                ConsulationDetail row = g.rows.get(i);
                int turnNo = i + 1;
                JSONObject translation = translationByRef.get(g.displayCode() + "-" + turnNo);
                sb.append("<article class=\"turn\" id=\"turn-").append(g.turnSeqs.get(i)).append("\">");
                sb.append("<div class=\"turn-head\"><strong>").append(zh ? "第" + turnNo + "轮" : "Turn " + turnNo).append("</strong></div>");

                String questionText;
                String answerText;
                String thinkingText;
                if (zh) {
                    // 有中文译文（英文/混合会话）优先用译文，缺失字段回退原文
                    String qZh = translation == null ? null : translation.getString(qField);
                    questionText = StringUtils.isNotBlank(qZh) ? qZh
                            : StringUtils.defaultIfBlank(prevReply, "（本轮无 AI 提问记录）");
                    String aZh = translation == null ? null : translation.getString(aField);
                    answerText = StringUtils.isNotBlank(aZh) ? aZh
                            : StringUtils.defaultIfBlank(
                                    StringUtils.defaultIfBlank(row.getCustomerMessage(), row.getAnswer()), "（未作答）");
                    String tZh = translation == null ? null : translation.getString(tField);
                    thinkingText = StringUtils.isNotBlank(tZh) ? tZh : extractThinking(row, true);
                } else {
                    questionText = translation == null ? TRANSLATION_MISSING_EN
                            : StringUtils.defaultIfBlank(translation.getString(qField), "(No AI question recorded for this turn)");
                    answerText = translation == null ? TRANSLATION_MISSING_EN
                            : StringUtils.defaultIfBlank(translation.getString(aField), "(No answer)");
                    String thinkingEn = translation == null ? null : translation.getString(tField);
                    thinkingText = StringUtils.isNotBlank(thinkingEn) ? thinkingEn
                            : (translation == null ? TRANSLATION_MISSING_EN : PLACEHOLDER_THINKING_EN);
                }

                sb.append("<div class=\"message assistant\" id=\"question-").append(g.turnSeqs.get(i)).append("\"><span class=\"role\">")
                        .append(zh ? "AI提问" : "AI Question").append("</span><p>")
                        .append(escapeHtml(questionText)).append("</p></div>");
                sb.append("<div class=\"message customer\"><span class=\"role\">")
                        .append(zh ? "客户回复" : "Customer Reply").append("</span><p>")
                        .append(escapeHtml(answerText)).append("</p></div>");
                sb.append("<div class=\"message thinking\"><span class=\"role\">")
                        .append(zh ? "AI思考记录" : "AI Thinking").append("</span><p class=\"muted\">")
                        .append(escapeHtml(thinkingText)).append("</p></div>");
                sb.append("</article>");

                // 本行存的 AI 回应是「下一轮」的提问，传递给下一轮展示
                prevReply = row.getCustomerReply();
            }
            if (lastGroup) {
                closingReply = prevReply;
            }
            sb.append("</div>");
        }
        // 对话结束语：最后一行存的 AI 回应（通常是确认/结束语），作为最后一条 AI 消息追加
        if (StringUtils.isNotBlank(closingReply) && !groups.isEmpty()) {
            QuestionGroup lastG = groups.get(groups.size() - 1);
            int closingTurnNo = lastG.rows.size() + 1;
            String closingText = closingReply;
            JSONObject closingTranslation = translationByRef.get(lastG.displayCode() + "-" + closingTurnNo);
            if (closingTranslation != null) {
                String t = closingTranslation.getString(qField);
                if (StringUtils.isNotBlank(t)) {
                    closingText = t;
                }
            }
            sb.append("<article class=\"turn closing-turn\"><div class=\"message assistant closing\"><span class=\"role\">")
                    .append(zh ? "AI结束语" : "AI Closing").append("</span><p>")
                    .append(escapeHtml(closingText)).append("</p></div></article>");
        }
        sb.append("</section>");
        return sb.toString();
    }

    /** 提取 AI 思考记录可读文本；空记录返回占位文案。 */
    private String extractThinking(ConsulationDetail row, boolean zh) {
        String raw = row.getReasoningSummary();
        if (StringUtils.isBlank(raw)) {
            return zh ? PLACEHOLDER_THINKING_ZH : PLACEHOLDER_THINKING_EN;
        }
        String trimmed = raw.trim();
        try {
            Object parsed = JSONObject.parse(trimmed);
            if (parsed instanceof JSONObject) {
                JSONObject obj = (JSONObject) parsed;
                for (String key : new String[]{"summary", "text", "content", "reasoning", "thinking"}) {
                    String value = obj.getString(key);
                    if (StringUtils.isNotBlank(value)) {
                        return value;
                    }
                }
                return obj.toJSONString();
            }
            return trimmed;
        } catch (Exception e) {
            return trimmed;
        }
    }

    // ---------------------------------------------------- refs

    /**
     * 渲染引用链接并校验映射：Qn-m 必须对应真实存在的轮次，Fn 必须对应真实存在的关注事项编号；
     * 无效引用直接剔除。无任何有效引用时不输出容器。
     */
    private void appendRefs(StringBuilder sb, JSONArray refs, List<QuestionGroup> groups,
                            int exceptionCount, boolean zh, boolean allowFindingRef) {
        if (refs == null || refs.isEmpty()) {
            return;
        }
        StringBuilder links = new StringBuilder();
        for (int i = 0; i < refs.size(); i++) {
            String ref = refs.getString(i);
            if (StringUtils.isBlank(ref)) {
                continue;
            }
            ref = ref.trim().toUpperCase(Locale.ROOT);
            if (ref.startsWith("F")) {
                if (!allowFindingRef) {
                    continue;
                }
                Integer no = parseInt(ref.substring(1));
                if (no != null && no >= 1 && no <= exceptionCount) {
                    links.append("<a class=\"ref\" href=\"#finding-").append(no).append("\">")
                            .append(zh ? "事项 " + String.format("%02d", no) : "Item " + String.format("%02d", no))
                            .append(" ↗</a>");
                }
                continue;
            }
            if (ref.startsWith("Q")) {
                int dash = ref.indexOf('-');
                if (dash < 0) {
                    continue;
                }
                Integer q = parseInt(ref.substring(1, dash));
                Integer m = parseInt(ref.substring(dash + 1));
                if (q == null || m == null) {
                    continue;
                }
                for (QuestionGroup g : groups) {
                    // 模型 refs 使用主题字典编号（displayCode），必须按编号匹配，不能按顺序索引
                    if (g.displayCode().equals("Q" + q) && m >= 1 && m <= g.turnSeqs.size()) {
                        links.append("<a class=\"ref\" href=\"#turn-").append(g.turnSeqs.get(m - 1)).append("\">")
                                .append(g.displayCode()).append(zh ? "·第" + m + "轮" : "·Turn " + m).append(" ↗</a>");
                        break;
                    }
                }
            }
        }
        if (links.length() > 0) {
            sb.append("<div class=\"evidence\">").append(zh ? "原文依据：" : "References: ").append(links).append("</div>");
        }
    }

    private Integer parseInt(String value) {
        try {
            return Integer.valueOf(value);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------- utils

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private String formatDate(String dateTime) {
        if (StringUtils.isBlank(dateTime)) {
            return "-";
        }
        String date = dateTime.trim();
        if (date.length() >= 10) {
            date = date.substring(0, 10);
        }
        return date.replace('-', '.');
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br/>");
    }
}
