package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 08:53
 * @Description: 短信发送频率限制记录。按手机号记录每次发送时间，用于一分钟内次数限制。
 * @Version: 1.0
 */
@Data
@Builder
@TableName("sms_send_limits")
public class SmsSendLimits {

    /** 接收短信验证码的手机号。 */
    private String phoneNumber;

    /** 发送时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String sendAt;
}
