package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.project.consulation.enums.ConsulStatusEnum;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:28
 * @Description: 咨询主表。记录一次客户咨询的基础信息、状态、来源用户和项目概要。
 * @Version: 1.0
 */
@Data
@TableName("consulation")
public class Consulation {

    /** 咨询主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 咨询编号，由 C + yyyyMMdd + 6 位递增流水号拼接生成，例如 C20250929000001。 */
    private String consulNo;

    /** Dify 会话 ID，用于保证同一会话只创建一条咨询主记录。 */
    private String conversationId;

    /** 会话开场白（按界面语言），报告对话原文的首轮 AI 提问。 */
    private String openingStatement;

    /** 前端创建会话时透传的开场白，仅用于接口入参，落库到 openingStatement。 */
    @TableField(exist = false)
    @JsonAlias("opening_message")
    private String openingMessage;

    /** 前端透传给 Dify 的业务会话映射 ID，仅用于接口入参，不落库。 */
    @TableField(exist = false)
    @JsonAlias("chat_session_id")
    private String chatSessionId;

    /** 咨询所属公司名称，用于 B 端按公司聚合和分页查询。 */
    private String companyName;

    /** 发起咨询的用户姓名。 */
    private String userName;

    /** 发起咨询的用户编号。 */
    private String userCode;

    /** 发起咨询的用户手机号。 */
    private String userPhone;

    /** 发起咨询的用户邮箱。 */
    private String userEmail;

    /** 咨询类型，对应 ConsulTypeEnum 的中文值。 */
    private String consulType;

    /** 咨询创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String consulTime;

    /** 咨询状态，对应 ConsulStatusEnum 的中文值，默认进行中。 */
    private String consulStatus = ConsulStatusEnum.RUNNING.getValue();


    /** 客户填写的项目名称。 */
    private String projectName;

    /** 客户填写的项目地点。 */
    private String projectLocation;

    /** 当前模型确认的项目阶段，例如可研阶段、实施阶段。 */
    private String projectStage;

    /** Dify 工作流状态，例如 active、finished。 */
    private String flowStatus;

    /** Dify 当前问题编号，例如 Q2。 */
    private String currentQ;

    /** 当前已处理的问答轮次。 */
    private Integer turnNo;

    /** 最近一轮客户输入，用于列表快速查看。 */
    private String lastCustomerMessage;

    /** 最近一轮模型回复，用于列表快速查看。 */
    private String lastCustomerReply;

    /** state.confirmed_information 原始 JSON，保存模型已确认的业务信息快照。 */
    private String confirmedInformation;

    /** state.milestones 原始 JSON，保存模型累计的里程碑信息快照。 */
    private String milestones;

    /** 咨询从创建到关闭的总耗时文本，例如 0小时3分12秒。 */
    private String costTime;

    /** 咨询完成后的整体总结，由总结模型基于全部问答明细生成。 */
    private String summary;


    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr = 0;

}
