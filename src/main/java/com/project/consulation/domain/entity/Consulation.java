package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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

    /** 咨询编号，由用户编号和用户维度流水号拼接生成，例如 10001001。 */
    private String consulNo;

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

    /** 咨询从创建到关闭的总耗时文本，例如 0小时3分12秒。 */
    private String costTime;


    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr = 0;

}
