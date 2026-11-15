package com.project.consulation.service;


import java.util.Map;

/**
 * @Author: ethan
 * @Description: 咨询完成后的整体总结与是否通过判断。咨询工作流走完（current_q=done）后异步触发：
 *               汇总该咨询的全部问答明细，调用 OpenAI 兼容端点生成整体总结和通过结论，
 *               回写咨询主表，并按通知配置发送邮件。
 * @Version: 1.0
 */
public interface ConsultSummaryService {

    /**
     * 异步触发一次咨询的总结、判定与邮件通知。立即返回，不阻塞调用方；
     * 内部所有异常只记录日志，不影响咨询主流程。
     *
     * @param consulNo 咨询编号
     */
    void triggerSummarizeAsync(String consulNo);

    /**
     * 报告就绪后按 notify_config 发送中英文两封通知邮件（咨询完成判定后与报告重新生成后共用）。
     *
     * @param consulNo 咨询编号
     * @return 任一语言发送成功返回 true；邮件未启用、配置缺失或记录不存在返回 false
     */
    boolean sendReportReadyMails(String consulNo);

    /**
     * 系统内置默认提示词（总结邮件链路）：key 为 questionPrompt/overallPrompt。
     * 供 console 配置页「载入默认值」使用。
     */
    Map<String, String> defaultPrompts();

}
