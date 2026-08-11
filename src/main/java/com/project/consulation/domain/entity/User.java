package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:00
 * @Description: C 端客户用户实体。记录注册用户的公司、联系方式、微信 openId 和账号状态。
 * @Version: 1.0
 */
@Data
@Builder
@ToString
@TableName("user")
public class User implements Serializable {

    /** 用户主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 业务用户编号，由 U + yyMMdd + 6 位当日递增流水号生成，例如 U260811000001。 */
    private String userCode;

    /** 用户姓名。 */
    private String userName;

    /** 所属公司名称。 */
    private String companyName;

    /** 用户手机号，注册和短信登录的唯一识别字段。 */
    private String phone;

    /** 用户邮箱，B 端维护用户时要求唯一。 */
    private String email;

    /** 用户职位。 */
    private String position;

    /** 用户状态，当前业务使用“正常”和“禁用”两个中文值。 */
    private String status;

    /** 注册时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String registerTime;

    /** 微信登录获取的 openId，用于微信绑定和微信登录。 */
    private String openId;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr = 0;
}
