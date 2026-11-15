package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: ethan
 * @Description: 通知配置表。单行配置（取 dr=0 最新一条），包含咨询完成通知邮件的 SMTP 配置、
 *               收件人，以及咨询总结/通过判断使用的 OpenAI 兼容模型端点配置。
 * @Version: 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("notify_config")
public class NotifyConfig {

    /** 主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** SMTP 服务器地址，例如 smtp.sina.net。 */
    private String smtpServer;

    /** SMTP 端口，465 走 SSL，587/25 走 STARTTLS。 */
    private Integer smtpPort;

    /** SMTP 登录账号（通常即发件邮箱地址）。 */
    private String smtpUsername;

    /** SMTP 登录密码或授权码。 */
    private String smtpPassword;

    /** 发件人显示名称，为空时使用 smtpUsername。 */
    private String senderName;

    /** 收件邮箱列表，多个用英文逗号或分号分隔。 */
    private String receiverEmails;

    /** 是否启用咨询完成邮件通知：1 启用，0 停用。 */
    @Builder.Default
    private Integer mailEnabled = 0;

    /** OpenAI 兼容端点 base-url，例如 https://api.deepseek.com。 */
    private String modelBaseUrl;

    /** OpenAI 兼容端点 api-key。 */
    private String modelApiKey;

    /** 模型名称，例如 deepseek-chat。 */
    private String modelName;

    /** 是否启用咨询完成后的整体总结与通过判断：1 启用，0 停用。 */
    @Builder.Default
    private Integer summaryEnabled = 0;

    /** 逐题评估提示词（总结邮件链路）；留空使用系统内置默认提示词。 */
    private String questionPrompt;

    /** 整体总结提示词（总结邮件链路）；留空使用系统内置默认提示词。 */
    private String overallPrompt;

    /** 交接报告主分析提示词；留空使用系统内置默认提示词。 */
    private String reportPrompt;

    /** 报告对话英译提示词；留空使用系统内置默认提示词。 */
    private String translateEnPrompt;

    /** 报告对话中译提示词；留空使用系统内置默认提示词。 */
    private String translateZhPrompt;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 更新时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String updateTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    @Builder.Default
    private Integer dr = 0;

}
