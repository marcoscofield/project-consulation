package com.project.consulation.common;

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

    SUCCESS(200, "操作成功"),

    FAILURE(400, "业务异常"),

    ERROR(500, "服务异常"),

    PARAM_ERROR(1001, "参数错误"),

    PARAM_NOT_NULL(1002, "参数不能为空"),

    GET_USER_FAIL(1003, "获取当前用户失败"),

    NO_LOGIN_SESSION(1004, "登录会话超时，请重新登录。"),

    USER_IS_DEACTIVATE(1005, "当前账号异常，无法登录"),

    REPEAT_SUBMIT(1006, "重复提交");

    /**
     * 状态码
     */
    final int code;
    /**
     * 消息内容
     */
    final String msg;
}

