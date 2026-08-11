# 项目开发注释

## 项目定位

这是一个基于 Spring Boot 2.7、MyBatis-Plus、MySQL、JWT、短信/邮件验证码和智能体工作流集成的智能咨询后端。系统大致分为 C 端客户注册登录与发起咨询、Dify/Coze 回写咨询问答、B 端后台查看用户和咨询记录三条主线。

## 目录职责

- `controller`: HTTP 接口层，统一返回 `Result`，通过 `@IgnoreAuth` 标记无需 JWT 的接口。
- `service` / `service.impl`: 业务编排层，包含用户注册登录、验证码、咨询创建、问答详情聚合、可靠度分析保存等核心逻辑。
- `mapper`: MyBatis-Plus BaseMapper 和少量 XML 自定义 SQL。
- `domain.entity`: 数据库实体。已补充 `@TableName` 和字段注释，表结构脚本见 `mysql-ddl.sql`。
- `domain.dto` / `domain.vo`: 请求入参 DTO 和展示层 VO。
- `config`: JWT 拦截器、MyBatis-Plus 分页插件、Web 拦截器注册和全局异常处理。
- `compent`: 外部能力集成，包括 Coze JWT 和访问令牌、阿里云短信、微信公众号 OAuth、系统 JWT。
- `common`: 统一响应体、状态码和常量。

## 核心流程

1. 用户注册：`UserController.register` 接收 `UserDto`，`UserServiceImpl.register` 校验手机号和 openId 唯一性，使用 `user_sequence_generator` 按日期递增生成 `UyyMMdd000001` 格式 `userCode`，写入 `user` 表并签发 JWT。
2. 用户登录：手机号登录先校验短信验证码，也可通过 `login.backend=true` 开启 `88888888` 后门验证码；微信登录按 openId 查询用户。
3. 接口鉴权：`JwtAuthInterceptor` 拦截所有请求，跳过 `@IgnoreAuth`，验证 `Authorization: Bearer ...`，并将用户信息写入 `UserContext`。
4. 咨询创建：`ConsulationServiceImpl.insertConsul` 通过 `consul_no_seq` 按日期递增生成 `CyyyyMMdd000001` 格式咨询编号，写入 `consulation`；Dify 场景下由 `conversation_id` 幂等创建或复用同一条咨询主记录。
5. 咨询问答：Coze 或前端仍可调用 `ConsulationController.insertConsulDetail` 写入 `consulation_detail`；Dify 场景由保存接口在每轮大模型回复后自动插入明细，并保留兼容旧 B 端的 `question`、`answer`、`advice`、`is_pass`、`is_second_answer` 字段。
6. 可靠度分析：`ReliabilityAnalysis.detail` 可能是普通文本，也可能是 markdown 代码块包裹的 JSON，详情查询时会尝试解析 JSON。
7. Dify 明细保存：Dify HTTP 节点调用 `POST /consulation-management/dify/report/save-lead-turn`，该入口与 `POST /consulation-management/consul/add/detail` 共用 `ConsulationDetail` 保存逻辑。后端先按 `conversation_id` 查找 `consulation`，再把状态机合并节点输出的 `customer_reply`、`reasoning_summary`、`state_json` 归一保存到 `consulation_detail`；当解析出的 `current_q` 为 `done` 或 `DONE` 时，同步把 `consulation.consul_status` 更新为 `填写完毕`。
8. B 端管理：后台账号走 `account` 表登录，JWT role 为 `manager`；用户和咨询列表按公司维度分页查询。

## 实体到表映射

- `Account` -> `account`
- `BaseEntity` -> `base_entity`，当前未被业务实体继承，DDL 中按实体文件保留
- `User` -> `user`
- `ConsulNoSeq` -> `consul_no_seq`
- `Consulation` -> `consulation`
- `ConsulationDetail` -> `consulation_detail`
- `ReliabilityAnalysis` -> `reliability_analysis`
- `GenerateQuestion` -> `generate_question`
- `SmsSendLimits` -> `sms_send_limits`
- `SmsVerificationCodes` -> `sms_verification_codes`
- `EamilSendLimits` -> `email_send_limits`，类名保留历史拼写，已用 `@TableName` 显式映射到正确表名
- `EmailVerificationCodes` -> `email_verification_codes`

## 数据库约定

- 时间字段在 Java 实体中多数为 `String`，项目工具类统一格式是 `yyyy-MM-dd HH:mm:ss`，DDL 使用 `DATETIME`，MySQL 可直接接收该字符串格式。
- 验证码表使用手机号或邮箱唯一键，配合 XML 中 `ON DUPLICATE KEY UPDATE` 保留最新验证码。
- 发送限流表不设置手机号或邮箱唯一键，保留一分钟内多条发送记录，才能让次数统计生效。
- `user_sequence_generator.seq_name` 是用户编号日期序列表主键，格式为 `yyMMdd`；用户编号格式为 `UyyMMdd000001`，同一天后 6 位流水号递增，第二天重新从 `000001` 开始。
- `consul_no_seq.seq_date` 是咨询编号日期序列表主键，格式为 `yyyyMMdd`；同一天的后 6 位流水号递增，第二天重新从 `000001` 开始。
- 业务代码主要使用逻辑关联字段，没有显式外键；新 DDL 也不强加外键，避免影响现有软删除和历史数据写入方式。
- Dify 明细保存接口的推荐请求体为：`consulNo`、`conversation_id`、`user_id`、`customer_message`、`customer_reply`、`reasoning_summary`、`state_json`。其中 `state_json` 来自状态机合并节点输出，后端会写入 `state` 列，并从中派生 `question_code`、`current_q`、`turn_no`、`flow_status`、`is_pass`、`is_second_answer`，同时同步 `consulation` 主表的项目快照与最近一轮回复。
- `consulation.conversation_id` 是 Dify 会话幂等键：不存在时创建新的 `consul_no`，存在时复用原 `consul_no`，保证 B 端同一个问答流程只看到一条咨询主记录。
- 当前未上线环境可以直接执行 `src/main/resources/mysql-ddl.sql` 或 `src/main/resources/dify-report-ddl.sql` 的 create-only 版本初始化数据库；后续如果已上线，再单独维护增量 `ALTER` 脚本。

## 维护注意点

- `application.yml` 和 `readme.md` 中存在数据库、JWT、短信、邮件、微信、OpenAI 等真实或疑似真实密钥。正式协作时建议迁移到环境变量或密钥管理服务，并轮换已经提交过的凭据。
- 后台账号密码当前明文比对，生产环境建议迁移为 bcrypt/argon2 哈希。
- `UserServiceImpl.pageList` 中关键字查询使用 `or()`，如果后续继续加条件，注意 MyBatis-Plus 条件分组，避免 OR 影响公司过滤。
- `BaseEntity` 目前没有 Lombok getter/setter，也没有被继承；如果要统一公共字段，建议改为抽象父类并让业务实体继承。
- 包名和类名中存在历史拼写 `consulation`、`Eamil`、`compent`，本次保持兼容，未做大范围重命名。
