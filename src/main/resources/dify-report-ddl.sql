-- Incremental MySQL DDL for replacing the Dify/Supabase save-lead-turn node.
-- Execute this on an existing consulation database.

-- Execute once. If these already exist, skip the two statements below.
ALTER TABLE `consulation`
    ADD COLUMN `conversation_id` VARCHAR(128) NULL COMMENT 'Dify 会话 ID，同一会话只对应一条咨询主记录'
    AFTER `consul_no`;

CREATE UNIQUE INDEX `uk_consulation_conversation_id`
    ON `consulation` (`conversation_id`);

-- Execute once for the Dify model-output based consultation summary fields.
ALTER TABLE `consulation`
    ADD COLUMN `project_stage` VARCHAR(64) NULL COMMENT '模型确认的项目阶段' AFTER `project_location`,
    ADD COLUMN `flow_status` VARCHAR(64) NULL COMMENT 'Dify 工作流状态' AFTER `project_stage`,
    ADD COLUMN `current_q` VARCHAR(32) NULL COMMENT 'Dify 当前问题编号' AFTER `flow_status`,
    ADD COLUMN `turn_no` INT NULL COMMENT '当前已处理的问答轮次' AFTER `current_q`,
    ADD COLUMN `last_customer_message` LONGTEXT NULL COMMENT '最近一轮客户输入' AFTER `turn_no`,
    ADD COLUMN `last_customer_reply` LONGTEXT NULL COMMENT '最近一轮模型回复' AFTER `last_customer_message`,
    ADD COLUMN `confirmed_information` LONGTEXT NULL COMMENT 'state.confirmed_information 原始 JSON' AFTER `last_customer_reply`,
    ADD COLUMN `milestones` LONGTEXT NULL COMMENT 'state.milestones 原始 JSON' AFTER `confirmed_information`;

CREATE INDEX `idx_consulation_flow_q`
    ON `consulation` (`flow_status`, `current_q`);

-- Execute once for the Dify model-output based turn detail fields.
ALTER TABLE `consulation_detail`
    ADD COLUMN `conversation_id` VARCHAR(128) NULL COMMENT 'Dify 会话 ID' AFTER `consul_no`,
    ADD COLUMN `user_id` VARCHAR(128) NULL COMMENT 'Dify 用户 ID' AFTER `conversation_id`,
    ADD COLUMN `question_code` VARCHAR(32) NULL COMMENT '本轮模型处理的问题编号，例如 Q1' AFTER `user_id`,
    ADD COLUMN `current_q` VARCHAR(32) NULL COMMENT '本轮结束后的当前问题编号' AFTER `question_code`,
    ADD COLUMN `turn_no` INT NULL COMMENT '本轮序号' AFTER `current_q`,
    ADD COLUMN `flow_status` VARCHAR(64) NULL COMMENT '本轮结束后的工作流状态' AFTER `turn_no`,
    ADD COLUMN `customer_message` LONGTEXT NULL COMMENT '客户本轮输入内容' AFTER `flow_status`,
    ADD COLUMN `customer_reply` LONGTEXT NULL COMMENT 'LLM 面向客户的回复内容' AFTER `customer_message`,
    ADD COLUMN `display_reply` LONGTEXT NULL COMMENT 'LLM 最终展示给客户的回复内容' AFTER `customer_reply`,
    ADD COLUMN `customer_message_summary` LONGTEXT NULL COMMENT 'report_record.customer_message_summary' AFTER `display_reply`,
    ADD COLUMN `answer_status` VARCHAR(32) NULL COMMENT 'report_record.answer_status' AFTER `customer_message_summary`,
    ADD COLUMN `processing_type` VARCHAR(64) NULL COMMENT 'report_record.processing_type' AFTER `answer_status`,
    ADD COLUMN `next_action` VARCHAR(128) NULL COMMENT 'report_record.next_action' AFTER `processing_type`,
    ADD COLUMN `extracted_information` LONGTEXT NULL COMMENT 'report_record.extracted_information 原始 JSON' AFTER `next_action`,
    ADD COLUMN `milestone_snapshot` LONGTEXT NULL COMMENT 'report_record.milestone_snapshot 原始 JSON' AFTER `extracted_information`,
    ADD COLUMN `report_record` LONGTEXT NULL COMMENT 'LLM 输出的本轮报告记录 JSON' AFTER `milestone_snapshot`,
    ADD COLUMN `state` LONGTEXT NULL COMMENT 'LLM 输出的完整状态 JSON' AFTER `report_record`,
    ADD COLUMN `reasoning_summary` LONGTEXT NULL COMMENT 'LLM 输出的推理摘要 JSON' AFTER `state`,
    ADD COLUMN `decision` LONGTEXT NULL COMMENT 'LLM 输出的动作决策 JSON' AFTER `reasoning_summary`,
    ADD COLUMN `retry_count` INT NULL COMMENT 'report_record.retry_count' AFTER `decision`,
    ADD COLUMN `skipped` VARCHAR(16) NULL COMMENT 'report_record.skipped' AFTER `retry_count`,
    ADD COLUMN `skip_reason` VARCHAR(255) NULL COMMENT 'report_record.skip_reason' AFTER `skipped`,
    ADD COLUMN `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间' AFTER `is_second_answer`;

CREATE INDEX `idx_consulation_detail_conversation`
    ON `consulation_detail` (`conversation_id`, `id`);

CREATE INDEX `idx_consulation_detail_status_q`
    ON `consulation_detail` (`flow_status`, `current_q`);

CREATE TABLE IF NOT EXISTS `dify_chat_session`
(
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Dify 会话映射主键',
    `chat_session_id` VARCHAR(64)  NOT NULL COMMENT '透传给 Dify 的不透明会话 ID',
    `user_id`         INT          NULL COMMENT '业务系统用户主键',
    `user_code`       VARCHAR(32)  NULL COMMENT '业务用户编号',
    `user_name`       VARCHAR(64)  NULL COMMENT '用户姓名快照',
    `user_phone`      VARCHAR(32)  NULL COMMENT '用户手机号快照',
    `user_email`      VARCHAR(128) NULL COMMENT '用户邮箱快照',
    `company_name`    VARCHAR(128) NULL COMMENT '用户公司快照',
    `status`          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT '会话状态',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `expire_time`     DATETIME     NULL COMMENT '过期时间，预留字段',
    `dr`              TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dify_chat_session_id` (`chat_session_id`),
    KEY `idx_dify_chat_session_user` (`user_code`, `create_time`),
    KEY `idx_dify_chat_session_status` (`status`, `dr`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Dify iframe 聊天会话与业务用户映射表';

CREATE TABLE IF NOT EXISTS `dify_report`
(
    `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Dify 报告主键',
    `conversation_id`   VARCHAR(128) NOT NULL COMMENT 'Dify 会话 ID',
    `user_id`           VARCHAR(128) NOT NULL COMMENT 'Dify 用户 ID',
    `consul_no`         VARCHAR(32)  NOT NULL COMMENT '后端咨询编号',
    `customer_message`  LONGTEXT     NULL COMMENT '客户本轮输入内容',
    `customer_reply`    LONGTEXT     NULL COMMENT 'LLM 面向客户的回复内容',
    `display_reply`     LONGTEXT     NULL COMMENT 'LLM 最终展示给客户的回复内容',
    `report_record`     LONGTEXT     NULL COMMENT 'LLM 输出的本轮报告记录 JSON',
    `state`             LONGTEXT     NULL COMMENT 'LLM 输出的完整状态 JSON',
    `reasoning_summary` LONGTEXT     NULL COMMENT 'LLM 输出的推理摘要 JSON',
    `decision`          LONGTEXT     NULL COMMENT 'LLM 输出的决策 JSON',
    `flow_status`       VARCHAR(64)  NULL COMMENT '当前工作流状态',
    `current_q`         VARCHAR(32)  NULL COMMENT '当前问题编号',
    `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_dify_report_conversation` (`conversation_id`, `id`),
    KEY `idx_dify_report_consul_no` (`consul_no`),
    KEY `idx_dify_report_user` (`user_id`),
    KEY `idx_dify_report_status_q` (`flow_status`, `current_q`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Dify 工作流每轮问答报告快照表';

-- If dify_report was created before customer_reply/display_reply were added, execute the two ADD COLUMN statements below manually.
-- ALTER TABLE `dify_report`
--     ADD COLUMN `customer_reply` LONGTEXT NULL COMMENT 'LLM 面向客户的回复内容' AFTER `customer_message`,
--     ADD COLUMN `display_reply` LONGTEXT NULL COMMENT 'LLM 最终展示给客户的回复内容' AFTER `customer_reply`;
