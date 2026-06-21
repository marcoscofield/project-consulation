package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 09:18
 * @Description: 邮件发送频率限制记录。类名保留历史拼写 Eamil，但数据库表显式映射到 email_send_limits。
 * @Version: 1.0
 */
@Data
@Builder
@TableName("email_send_limits")
public class EamilSendLimits {

    /** 收件邮箱，用于统计一分钟内发送次数。 */
    private String email;

    /** 发送时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String sendAt;
}
