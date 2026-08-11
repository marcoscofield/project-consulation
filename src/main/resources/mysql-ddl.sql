-- MySQL DDL for project-consulation.
-- Generated from src/main/java/com/project/consulation/domain/entity and current Mapper XML usage.
-- Target: MySQL 8.x, character set utf8mb4.

CREATE DATABASE IF NOT EXISTS `consulation`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `consulation`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `generate_question`;
DROP TABLE IF EXISTS `dify_report`;
DROP TABLE IF EXISTS `dify_chat_session`;
DROP TABLE IF EXISTS `reliability_analysis`;
DROP TABLE IF EXISTS `consulation_detail`;
DROP TABLE IF EXISTS `consulation_question`;
DROP TABLE IF EXISTS `consulation`;
DROP TABLE IF EXISTS `consul_no_seq`;
DROP TABLE IF EXISTS `email_verification_codes`;
DROP TABLE IF EXISTS `email_send_limits`;
DROP TABLE IF EXISTS `sms_verification_codes`;
DROP TABLE IF EXISTS `sms_send_limits`;
DROP TABLE IF EXISTS `user_sequence_generator`;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS `account`;
DROP TABLE IF EXISTS `base_entity`;

-- Entity: BaseEntity
-- Note: 当前业务实体尚未继承 BaseEntity，此表仅按实体文件生成，业务代码暂未使用。
CREATE TABLE `base_entity`
(
    `id`          INT          NOT NULL AUTO_INCREMENT COMMENT '通用自增主键',
    `dr`          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    `create_time` DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '通用基础实体字段表';

-- Entity: Account
CREATE TABLE `account`
(
    `id`        INT          NOT NULL AUTO_INCREMENT COMMENT '后台账号主键',
    `user_name` VARCHAR(64)  NOT NULL COMMENT '后台登录用户名',
    `password`  VARCHAR(255) NOT NULL COMMENT '后台登录密码，当前代码按明文比对',
    `dr`        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除或停用',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_user_name` (`user_name`),
    KEY `idx_account_dr` (`dr`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'B 端后台登录账号表';

-- Entity: User
CREATE TABLE `user`
(
    `id`            INT          NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    `user_code`     VARCHAR(32)  NOT NULL COMMENT '业务用户编号，由 user_sequence_generator 生成',
    `user_name`     VARCHAR(64)  NOT NULL COMMENT '用户姓名',
    `company_name`  VARCHAR(128) NULL COMMENT '所属公司名称',
    `phone`         VARCHAR(32)  NOT NULL COMMENT '手机号，短信登录唯一识别字段',
    `email`         VARCHAR(128) NOT NULL COMMENT '邮箱',
    `position`      VARCHAR(64)  NULL COMMENT '职位',
    `status`        VARCHAR(16)  NOT NULL DEFAULT '正常' COMMENT '用户状态：正常、禁用',
    `register_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `open_id`       VARCHAR(128) NULL COMMENT '微信 openId',
    `dr`            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_user_code` (`user_code`),
    UNIQUE KEY `uk_user_phone` (`phone`),
    UNIQUE KEY `uk_user_email` (`email`),
    KEY `idx_user_company_name` (`company_name`),
    KEY `idx_user_open_id` (`open_id`),
    KEY `idx_user_status_dr` (`status`, `dr`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C 端客户用户表';

-- Runtime helper table used by UserSequenceGeneratorMapper.
CREATE TABLE `user_sequence_generator`
(
    `seq_name`  VARCHAR(64) NOT NULL COMMENT '序列名称，用户编号按 yyMMdd 日期维护，例如 260811',
    `seq_value` INT         NOT NULL DEFAULT 0 COMMENT '当前日期已生成的最大用户流水号',
    PRIMARY KEY (`seq_name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '用户编号日期维度序列表';

-- Entity: SmsSendLimits
-- Note: 不设置手机号唯一键，保留一分钟内多条发送记录，才能正确统计发送频率。
CREATE TABLE `sms_send_limits`
(
    `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '发送限制记录主键',
    `phone_number` VARCHAR(32) NOT NULL COMMENT '接收短信验证码的手机号',
    `send_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_sms_send_limits_phone_time` (`phone_number`, `send_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '短信验证码发送频率限制表';

-- Entity: SmsVerificationCodes
CREATE TABLE `sms_verification_codes`
(
    `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '短信验证码记录主键',
    `phone_number` VARCHAR(32) NOT NULL COMMENT '手机号',
    `code`         VARCHAR(8)  NOT NULL COMMENT '验证码',
    `created_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `expired_at`   DATETIME    NOT NULL COMMENT '过期时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sms_verification_phone` (`phone_number`),
    KEY `idx_sms_verification_expired_at` (`expired_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '短信验证码表';

-- Entity: EamilSendLimits
-- Note: Java 类名保留历史拼写 EamilSendLimits，实体已通过 @TableName 显式映射到 email_send_limits。
CREATE TABLE `email_send_limits`
(
    `id`      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '发送限制记录主键',
    `email`   VARCHAR(128) NOT NULL COMMENT '收件邮箱',
    `send_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_email_send_limits_email_time` (`email`, `send_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '邮件验证码发送频率限制表';

-- Entity: EmailVerificationCodes
CREATE TABLE `email_verification_codes`
(
    `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '邮箱验证码记录主键',
    `email`      VARCHAR(128) NOT NULL COMMENT '邮箱地址',
    `code`       VARCHAR(8)   NOT NULL COMMENT '验证码',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `expired_at` DATETIME     NOT NULL COMMENT '过期时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_email_verification_email` (`email`),
    KEY `idx_email_verification_expired_at` (`expired_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '邮箱验证码表';

-- Entity: ConsulNoSeq
CREATE TABLE `consul_no_seq`
(
    `seq_date`  CHAR(8) NOT NULL COMMENT '编号日期，格式 yyyyMMdd',
    `seq_value` INT     NOT NULL DEFAULT 0 COMMENT '当前日期已生成的最大咨询流水号',
    PRIMARY KEY (`seq_date`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '咨询编号日期维度序列表';

-- Entity: Consulation
CREATE TABLE `consulation`
(
    `id`               INT          NOT NULL AUTO_INCREMENT COMMENT '咨询主键',
    `consul_no`        VARCHAR(32)  NOT NULL COMMENT '咨询编号',
    `conversation_id`  VARCHAR(128) NULL COMMENT 'Dify 会话 ID，同一会话只对应一条咨询主记录',
    `company_name`     VARCHAR(128) NULL COMMENT '咨询所属公司名称',
    `user_name`        VARCHAR(64)  NULL COMMENT '发起咨询的用户姓名',
    `user_code`        VARCHAR(32)  NULL COMMENT '发起咨询的用户编号',
    `user_phone`       VARCHAR(32)  NULL COMMENT '发起咨询的用户手机号',
    `user_email`       VARCHAR(128) NULL COMMENT '发起咨询的用户邮箱',
    `consul_type`      VARCHAR(64)  NULL COMMENT '咨询类型，对应 ConsulTypeEnum 中文值',
    `consul_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '咨询创建时间',
    `consul_status`    VARCHAR(32)  NOT NULL DEFAULT '进行中' COMMENT '咨询状态，对应 ConsulStatusEnum 中文值',
    `project_name`     VARCHAR(128) NULL COMMENT '项目名称',
    `project_location` VARCHAR(255) NULL COMMENT '项目地点',
    `project_stage`    VARCHAR(64)  NULL COMMENT '模型确认的项目阶段',
    `flow_status`      VARCHAR(64)  NULL COMMENT 'Dify 工作流状态',
    `current_q`        VARCHAR(32)  NULL COMMENT 'Dify 当前问题编号',
    `turn_no`          INT          NULL COMMENT '当前已处理的问答轮次',
    `last_customer_message` LONGTEXT NULL COMMENT '最近一轮客户输入',
    `last_customer_reply`   LONGTEXT NULL COMMENT '最近一轮模型回复',
    `confirmed_information` LONGTEXT NULL COMMENT 'state.confirmed_information 原始 JSON',
    `milestones`       LONGTEXT     NULL COMMENT 'state.milestones 原始 JSON',
    `cost_time`        VARCHAR(64)  NULL COMMENT '咨询总耗时文本',
    `dr`               TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_consulation_consul_no` (`consul_no`),
    UNIQUE KEY `uk_consulation_conversation_id` (`conversation_id`),
    KEY `idx_consulation_company` (`company_name`),
    KEY `idx_consulation_user_code` (`user_code`),
    KEY `idx_consulation_status_dr` (`consul_status`, `dr`),
    KEY `idx_consulation_flow_q` (`flow_status`, `current_q`),
    KEY `idx_consulation_time` (`consul_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '咨询主表';

-- Entity: ConsulationQuestion
CREATE TABLE `consulation_question`
(
    `id`            INT         NOT NULL AUTO_INCREMENT COMMENT '问题字典主键',
    `question_code` VARCHAR(32) NOT NULL COMMENT '问题编号，例如 Q1',
    `question_text` LONGTEXT    NOT NULL COMMENT '问题展示文案',
    `sort_no`       INT         NOT NULL COMMENT '排序号，Q1=1',
    `status`        VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态，ACTIVE 表示启用',
    `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `dr`            TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_consulation_question_code` (`question_code`),
    KEY `idx_consulation_question_status` (`status`, `dr`, `sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '咨询问题字典表';

INSERT INTO `consulation_question` (`question_code`, `question_text`, `sort_no`, `status`, `dr`)
VALUES ('Q1', '麻烦您先提供一下项目基本情况，包括公司名称、项目名称和项目所在地，方便我们后续推进相关工作', 1, 'ACTIVE', 0),
       ('Q2', '请问当前交流主要用于可研阶段，还是项目实施阶段？', 2, 'ACTIVE', 0),
       ('Q3', '想了解一下，购买我司设备所需要的资金来源大约何时可以落实？', 3, 'ACTIVE', 0),
       ('Q4', '想了解一下，项目预计在哪年哪月正式投产？', 4, 'ACTIVE', 0),
       ('Q5', '想了解一下，项目土建预计在哪年哪月开始？土建周期大概多少个月？', 5, 'ACTIVE', 0),
       ('Q6', '想请教一下，针对本项目涉及我司设备的采购部分，贵司预计什么时候可以完成招标或相应的采购决策流程?如果目前还没有明确时间，提供大致时间范围也可以。', 6, 'ACTIVE', 0),
       ('Q7', '贵司是否已委托行业内设计院进行工艺设计？何时可以提供询价数据单？贵方的询价数据单是基于过滤工艺段的工艺计算还是中试实验？', 7, 'ACTIVE', 0),
       ('Q8', '我们想了解一下贵司是否有国际贸易的经验？是否可以自行进口大型设备？是否具备开立信用证付款的能力？', 8, 'ACTIVE', 0)
ON DUPLICATE KEY UPDATE `question_text` = VALUES(`question_text`),
                        `sort_no` = VALUES(`sort_no`),
                        `status` = VALUES(`status`),
                        `dr` = VALUES(`dr`);

-- Entity: ConsulationDetail
CREATE TABLE `consulation_detail`
(
    `id`                       INT          NOT NULL AUTO_INCREMENT COMMENT '问答明细主键',
    `consul_no`                VARCHAR(32)  NOT NULL COMMENT '关联咨询编号',
    `conversation_id`          VARCHAR(128) NULL COMMENT 'Dify 会话 ID',
    `user_id`                  VARCHAR(128) NULL COMMENT 'Dify 用户 ID',
    `question_code`            VARCHAR(32)  NULL COMMENT '本轮模型处理的问题编号，例如 Q1',
    `current_q`                VARCHAR(32)  NULL COMMENT '本轮结束后的当前问题编号',
    `turn_no`                  INT          NULL COMMENT '本轮序号',
    `flow_status`              VARCHAR(64)  NULL COMMENT '本轮结束后的工作流状态',
    `customer_message`         LONGTEXT     NULL COMMENT '客户本轮输入内容',
    `customer_reply`           LONGTEXT     NULL COMMENT 'LLM 面向客户的回复内容',
    `state`                    LONGTEXT     NULL COMMENT '状态机合并后的完整状态 JSON，对应 Dify state_json',
    `reasoning_summary`        LONGTEXT     NULL COMMENT '状态机合并后的本轮判断摘要',
    `question`                 LONGTEXT     NULL COMMENT '兼容旧 B 端：咨询问题；Dify 场景通常为空，展示时通过 question_code 关联 consulation_question',
    `answer`                   LONGTEXT     NULL COMMENT '兼容旧 B 端：客户回答，Dify 场景默认取 customer_message',
    `advice`                   LONGTEXT     NULL COMMENT '兼容旧 B 端：判定依据，Dify 场景默认取 reasoning_summary',
    `is_pass`                  VARCHAR(16)  NULL COMMENT '兼容旧 B 端：通过、不通过',
    `is_second_answer`         VARCHAR(16)  NULL COMMENT '兼容旧 B 端：是否多次回复，是、否',
    `create_time`              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `dr`                       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标识：0 正常，1 删除',
    PRIMARY KEY (`id`),
    KEY `idx_consulation_detail_consul_no` (`consul_no`),
    KEY `idx_consulation_detail_conversation` (`conversation_id`, `id`),
    KEY `idx_consulation_detail_latest` (`consul_no`, `question_code`, `id`),
    KEY `idx_consulation_detail_status_q` (`flow_status`, `current_q`),
    KEY `idx_consulation_detail_dr` (`dr`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '咨询问答明细表';

-- Entity: ReliabilityAnalysis
CREATE TABLE `reliability_analysis`
(
    `id`        INT         NOT NULL AUTO_INCREMENT COMMENT '可靠度分析主键',
    `consul_no` VARCHAR(32) NOT NULL COMMENT '关联咨询编号',
    `detail`    LONGTEXT    NULL COMMENT '可靠度分析详情，可能是文本或 JSON markdown 代码块',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_reliability_analysis_consul_no` (`consul_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '可靠度分析表';

-- Entity: GenerateQuestion
CREATE TABLE `generate_question`
(
    `id`        INT         NOT NULL AUTO_INCREMENT COMMENT '生成问题主键',
    `consul_no` VARCHAR(32) NOT NULL COMMENT '关联咨询编号',
    `question`  TEXT        NULL COMMENT '生成的问题文本',
    `type`      VARCHAR(64) NOT NULL COMMENT '问题类型',
    PRIMARY KEY (`id`),
    KEY `idx_generate_question_consul_type` (`consul_no`, `type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '生成问题记录表';

-- Entity: DifyChatSession
CREATE TABLE `dify_chat_session`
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

-- Entity: DifyReport
CREATE TABLE `dify_report`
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

SET FOREIGN_KEY_CHECKS = 1;
