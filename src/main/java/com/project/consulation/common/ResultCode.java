package com.project.consulation.common;

import com.project.consulation.untils.MessageUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 返回码实现
 *
 * @author pangu
 */

@Getter
@AllArgsConstructor
public enum ResultCode implements IResultCode {

    SUCCESS(200, "result.success"),

    FAILURE(400, "result.failure"),

    ERROR(500, "result.error"),

    PARAM_ERROR(1001, "result.paramError"),

    PARAM_NOT_NULL(1002, "result.paramNotNull"),

    GET_USER_FAIL(1003, "result.getUserFail"),

    NO_LOGIN_SESSION(1004, "result.noLoginSession"),

    USER_IS_DEACTIVATE(1005, "result.userDeactivated"),

    REPEAT_SUBMIT(1006, "result.repeatSubmit");

    /**
     * 状态码
     */
    final int code;
    /**
     * 消息内容（i18n 资源 key，实际文案按请求语言从 i18n/messages 解析）
     */
    final String msg;

    @Override
    public String getMsg() {
        return MessageUtil.get(msg);
    }
}

