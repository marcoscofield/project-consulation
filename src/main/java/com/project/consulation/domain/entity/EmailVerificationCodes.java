package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-26 22:13
 * @Description: 邮箱验证码。每个邮箱保留一条最新验证码，通过唯一键执行覆盖写入。
 * @Version: 1.0
 */
@Data
@TableName("email_verification_codes")
public class EmailVerificationCodes {

    /** 邮箱地址，也是验证码查询和覆盖写入的唯一业务键。 */
    private String email;

    /** 六位数字验证码。 */
    private String code;

    /** 验证码创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createdAt;

    /** 验证码过期时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String expiredAt;
}
