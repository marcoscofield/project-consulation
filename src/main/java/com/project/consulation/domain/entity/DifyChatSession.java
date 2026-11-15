package com.project.consulation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Dify iframe 聊天会话与业务系统登录用户的映射。
 */
@Data
@TableName("dify_chat_session")
public class DifyChatSession {

    /** 会话映射主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 透传给 Dify 的不透明会话 ID。 */
    private String chatSessionId;

    /** 业务系统用户主键。 */
    private Integer userId;

    /** 业务用户编号。 */
    private String userCode;

    /** 用户姓名快照。 */
    private String userName;

    /** 用户手机号快照。 */
    private String userPhone;

    /** 用户邮箱快照。 */
    private String userEmail;

    /** 用户公司快照。 */
    private String companyName;

    /** 会话开场白（按界面语言），创建会话时由前端传入，落库到咨询主表。 */
    private String openingStatement;

    /** 会话状态，ACTIVE 表示可用于 Dify 回调归属识别。 */
    private String status;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 过期时间，暂不强制校验，预留给后续清理策略。 */
    private String expireTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr = 0;
}
