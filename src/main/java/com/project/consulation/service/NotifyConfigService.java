package com.project.consulation.service;


import com.project.consulation.domain.entity.NotifyConfig;

import java.util.List;

/**
 * @Author: ethan
 * @Description: 通知配置（邮箱 + 总结模型）读取与保存，以及 SMTP 邮件发送。
 * @Version: 1.0
 */
public interface NotifyConfigService {

    /** 获取当前生效配置，未配置时返回 null。 */
    NotifyConfig getConfig();

    /** 保存配置：已有配置则更新，否则新增（始终保持单行）。 */
    NotifyConfig saveConfig(NotifyConfig config);

    /**
     * 使用给定配置发送 HTML 邮件。
     *
     * @param config  SMTP 配置
     * @param toList  收件人列表
     * @param subject 邮件主题
     * @param html    HTML 正文
     * @throws Exception 发送失败时抛出，由调用方记录
     */
    void sendMail(NotifyConfig config, List<String> toList, String subject, String html) throws Exception;

    /**
     * 使用给定配置发送 HTML 邮件，可携带单个附件（如交接报告 HTML 文件）。
     *
     * @param attachmentName  附件显示文件名（自动 MIME 编码，支持中文）；为 null 时不带附件
     * @param attachmentBytes 附件内容字节；为 null 时不带附件
     */
    void sendMail(NotifyConfig config, List<String> toList, String subject, String html,
                  String attachmentName, byte[] attachmentBytes) throws Exception;

    /** 按当前库内配置发送测试邮件；toEmail 为空时发送到配置中的收件人列表。 */
    void sendTestMail(String toEmail) throws Exception;

    /** 解析配置中的收件人列表（逗号/分号分隔），去空白去空项。 */
    List<String> parseReceivers(NotifyConfig config);

}
