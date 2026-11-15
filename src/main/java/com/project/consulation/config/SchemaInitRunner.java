package com.project.consulation.config;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Author: ethan
 * @Description: 启动时初始化咨询总结通知功能所需的库表结构，避免各环境手工执行 DDL：
 *               1. notify_config 表不存在则创建；
 *               2. consulation 表缺少 summary 列则追加；
 *               3. notify_config 为空时，用 application.yml 的 email.* 预填一行 SMTP 配置（默认停用）。
 *               任一步骤失败只记录日志，不阻断应用启动。
 * @Version: 1.0
 */
@Component
@Slf4j
public class SchemaInitRunner implements ApplicationRunner {

    private static final String CREATE_NOTIFY_CONFIG_SQL =
            "CREATE TABLE IF NOT EXISTS notify_config ("
            + " id INT AUTO_INCREMENT PRIMARY KEY,"
            + " smtp_server VARCHAR(128) NULL COMMENT 'SMTP 服务器',"
            + " smtp_port INT NULL COMMENT 'SMTP 端口',"
            + " smtp_username VARCHAR(128) NULL COMMENT 'SMTP 账号/发件邮箱',"
            + " smtp_password VARCHAR(255) NULL COMMENT 'SMTP 密码或授权码',"
            + " sender_name VARCHAR(128) NULL COMMENT '发件人显示名',"
            + " receiver_emails TEXT NULL COMMENT '收件人，逗号或分号分隔',"
            + " mail_enabled INT DEFAULT 0 COMMENT '是否启用邮件通知 1/0',"
            + " model_base_url VARCHAR(255) NULL COMMENT 'OpenAI 兼容端点 base-url',"
            + " model_api_key VARCHAR(255) NULL COMMENT 'OpenAI 兼容端点 api-key',"
            + " model_name VARCHAR(128) NULL COMMENT '模型名称',"
            + " summary_enabled INT DEFAULT 0 COMMENT '是否启用总结判定 1/0',"
            + " create_time VARCHAR(32) NULL,"
            + " update_time VARCHAR(32) NULL,"
            + " dr INT DEFAULT 0"
            + " ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='咨询完成通知配置'";

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Value("${email.smtp-server:}")
    private String defaultSmtpServer;
    @Value("${email.smtp-port:465}")
    private Integer defaultSmtpPort;
    @Value("${email.smtp-username:}")
    private String defaultSmtpUsername;
    @Value("${email.smtp-password:}")
    private String defaultSmtpPassword;

    @Override
    public void run(ApplicationArguments args) {
        createNotifyConfigTable();
        createConsultReportTable();
        addConsulationSummaryColumnIfMissing();
        addConsulationDetailAiColumnsIfMissing();
        prefillNotifyConfigIfEmpty();
    }

    private static final String CREATE_CONSULT_REPORT_SQL =
            "CREATE TABLE IF NOT EXISTS consult_report ("
            + " id INT AUTO_INCREMENT PRIMARY KEY,"
            + " consul_no VARCHAR(64) NOT NULL COMMENT '咨询编号',"
            + " report_json MEDIUMTEXT NULL COMMENT '结构化报告 JSON（中英双语，含引用编号）',"
            + " html_zh MEDIUMTEXT NULL COMMENT '中文版完整报告 HTML',"
            + " html_en MEDIUMTEXT NULL COMMENT '英文版完整报告 HTML',"
            + " create_time VARCHAR(32) NULL,"
            + " update_time VARCHAR(32) NULL,"
            + " dr INT DEFAULT 0,"
            + " UNIQUE KEY uk_consul_no (consul_no)"
            + " ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户项目交接报告'";

    private void createConsultReportTable() {
        try {
            jdbcTemplate.execute(CREATE_CONSULT_REPORT_SQL);
            log.info("consult_report 表检查/创建完成");
        } catch (Exception e) {
            log.error("consult_report 表创建失败（不影响启动，报告功能不可用）", e);
        }
    }

    private void createNotifyConfigTable() {
        try {
            jdbcTemplate.execute(CREATE_NOTIFY_CONFIG_SQL);
            log.info("notify_config 表检查/创建完成");
        } catch (Exception e) {
            log.error("notify_config 表创建失败（不影响启动，相关功能不可用）", e);
        }
    }

    private void addConsulationSummaryColumnIfMissing() {
        try {
            List<String> columns = jdbcTemplate.queryForList(
                    "SELECT column_name FROM information_schema.columns "
                    + "WHERE table_schema = DATABASE() AND table_name = 'consulation' AND column_name = 'summary'",
                    String.class);
            if (columns.isEmpty()) {
                jdbcTemplate.execute("ALTER TABLE consulation ADD COLUMN summary TEXT NULL COMMENT '咨询整体总结'");
                log.info("consulation 表已追加 summary 列");
            }
        } catch (Exception e) {
            log.error("consulation 表 summary 列检查/追加失败（不影响启动，总结回写会失败）", e);
        }
    }

    private void addConsulationDetailAiColumnsIfMissing() {
        addDetailColumnIfMissing("ai_summary", "TEXT NULL COMMENT 'AI 按题总结：回答汇总'");
        addDetailColumnIfMissing("ai_pass", "VARCHAR(16) NULL COMMENT 'AI 按题总结：结论'");
        addDetailColumnIfMissing("ai_reason", "TEXT NULL COMMENT 'AI 按题总结：判断依据'");
    }

    private void addDetailColumnIfMissing(String columnName, String columnDef) {
        try {
            List<String> columns = jdbcTemplate.queryForList(
                    "SELECT column_name FROM information_schema.columns "
                    + "WHERE table_schema = DATABASE() AND table_name = 'consulation_detail' AND column_name = '"
                    + columnName + "'",
                    String.class);
            if (columns.isEmpty()) {
                jdbcTemplate.execute("ALTER TABLE consulation_detail ADD COLUMN " + columnName + " " + columnDef);
                log.info("consulation_detail 表已追加 {} 列", columnName);
            }
        } catch (Exception e) {
            log.error("consulation_detail 表 {} 列检查/追加失败（不影响启动，按题总结回写会失败）", columnName, e);
        }
    }

    private void prefillNotifyConfigIfEmpty() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM notify_config WHERE dr = 0", Integer.class);
            if (count != null && count == 0) {
                jdbcTemplate.update(
                        "INSERT INTO notify_config (smtp_server, smtp_port, smtp_username, smtp_password,"
                        + " mail_enabled, summary_enabled, create_time, dr) VALUES (?,?,?,?,0,0,"
                        + " DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), 0)",
                        defaultSmtpServer, defaultSmtpPort, defaultSmtpUsername, defaultSmtpPassword);
                log.info("notify_config 为空，已用 application.yml 的 email.* 预填 SMTP（邮件与总结默认停用）");
            }
        } catch (Exception e) {
            log.error("notify_config 预填失败（不影响启动）", e);
        }
    }

}
