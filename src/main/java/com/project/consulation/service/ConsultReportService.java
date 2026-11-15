package com.project.consulation.service;

import com.project.consulation.domain.entity.ConsultReport;

import java.util.Map;

/**
 * @Author: ethan
 * @Description: 客户项目交接报告服务。基于完整问答记录调用大模型生成结构化报告（中英双语），
 *               渲染为自包含 HTML 落库；console 报告页、邮件链接与邮件附件复用同一份 HTML。
 *               报告页通过 HMAC 签名链接免登录只读访问。
 * @Version: 1.0
 */
public interface ConsultReportService {

    /** 同步生成交接报告（LLM + 双语渲染 + 落库覆盖），返回落库后的报告对象（含双语 HTML）。失败抛异常由调用方记录。 */
    ConsultReport generateReport(String consulNo) throws Exception;

    /** 异步触发生成（调用方事务未提交时等提交后执行）；失败仅记录日志，不影响主流程。 */
    void triggerGenerateAsync(String consulNo);

    /** 异步触发生成，并在生成成功后执行回调（如重发通知邮件）；回调异常仅记录日志。 */
    void triggerGenerateAsync(String consulNo, Runnable afterSuccess);

    /**
     * 系统内置默认提示词（报告链路）：key 为 reportPrompt/translateEnPrompt/translateZhPrompt。
     * 供 console 配置页「载入默认值」使用。
     */
    Map<String, String> defaultPrompts();

    /** 报告页访问路径（相对路径，含 consulNo/lang/expire/token 签名参数），console 跳转用。 */
    String buildSignedUrl(String consulNo, String lang);

    /** 报告页绝对 URL（public-base-url + 签名路径），邮件链接用。 */
    String buildAbsoluteUrl(String consulNo, String lang);

    /** 校验签名与有效期，返回对应语言的报告 HTML；校验失败或报告不存在返回 null。 */
    String renderView(String consulNo, String lang, Long expire, String token);
}
