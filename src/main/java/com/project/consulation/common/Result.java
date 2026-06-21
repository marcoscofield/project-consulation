//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.project.consulation.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;

/**
 * 统一响应消息报文
 *
 * @param <T> 　T对象
 * @author huanghao
 */
@Data
@Getter
@ApiModel(value = "统一响应消息报文")
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;


    private Boolean success;

    @ApiModelProperty(value = "状态码", required = true)
    private Serializable code;

    @ApiModelProperty(value = "消息内容", required = true)
    private String message;

    @ApiModelProperty(value = "时间戳", required = true)
    private long time;

    @ApiModelProperty(value = "业务数据")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private T data;


    private String path;


    private Long timestamp;


    private String msg;


    private Long trackId;


    private Result() {
        this.time = System.currentTimeMillis();
    }

    private Result(IResultCode resultCode) {
        this(resultCode, null, resultCode.getMsg());
    }

    private Result(IResultCode resultCode, String msg) {

        this(resultCode, null, msg);
    }


    private Result(IResultCode resultCode, String msg, boolean flag) {
        this(resultCode, null, msg);

        this.success = flag;
    }

    private Result(IResultCode resultCode, T payload) {
        this(resultCode, payload, resultCode.getMsg());
    }

    private Result(IResultCode resultCode, T payload, String msg) {
        this(resultCode.getCode(), payload, msg);
    }

    private Result(IResultCode resultCode, T payload, String msg, boolean falg) {
        this(resultCode.getCode(), payload, msg, falg);
    }

    private Result(Serializable code, T payload, String msg) {

        this.success = true;

        this.code = code;
        this.data = payload;
        this.message = msg;
        this.time = System.currentTimeMillis();
    }

    private Result(Serializable code, T payload, String msg, boolean flag) {

        this.success = flag;

        this.code = code;
        this.data = payload;
        this.message = msg;
        this.time = System.currentTimeMillis();
    }


    /**
     * 返回状态码
     *
     * @param resultCode 状态码
     * @param <T>        泛型标识
     * @return ApiResult
     */
    public static <T> Result<T> success(IResultCode resultCode) {
        return new Result<>(resultCode);
    }

    /**
     * @Desc 默认的成功
     * @Author BrightSpring
     * @Date 2022/2/28
     */
    public static <T> Result<T> success() {
        return new Result<>(ResultCode.SUCCESS);
    }

    public static <T> Result<T> success(String msg) {
        return new Result<>(ResultCode.SUCCESS, msg);
    }

    public static <T> Result<T> success(IResultCode resultCode, String msg) {
        return new Result<>(resultCode, msg);
    }

    public static <T> Result<T> payload(T payload) {
        return payload(payload, EvConstant.CommonMessage.DEFAULT_SUCCESS_MESSAGE);
    }

    public static <List> Result<List> payload(java.util.List payload) {
        return (Result<List>) payload(payload, EvConstant.CommonMessage.DEFAULT_SUCCESS_MESSAGE);
    }

    public static <T> Result<T> payload(T payload, String msg) {
        return payload(ResultCode.SUCCESS.code, payload, msg);
    }

    public static <T> Result<T> payload(int code, T payload, String msg) {
        return new Result<>(code, payload, payload == null ? EvConstant.CommonMessage.DEFAULT_NULL_MESSAGE : msg);
    }

    public static <T> Result<T> fail() {
        return new Result<>(ResultCode.FAILURE, ResultCode.FAILURE.getMsg());
    }

    public static <T> Result<T> fail(String msg) {
        return new Result<>(ResultCode.FAILURE, msg);
    }

    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, null, msg);
    }

    public static <T> Result<T> fail(IResultCode resultCode) {
        return new Result<>(resultCode, resultCode.getMsg(), false);
    }

    public static <T> Result<T> fail(IResultCode resultCode, String msg, boolean flg) {
        return new Result<>(resultCode, msg, flg);
    }

    public static <T> Result<T> fail(IResultCode resultCode, T payload) {
        return new Result<>(resultCode.getCode(), payload, resultCode.getMsg());
    }

    public static <T> Result<T> fail(IResultCode resultCode, T payload,boolean falg) {
        return new Result<>(resultCode.getCode(), payload, resultCode.getMsg(),falg);
    }

    public static <T> Result<T> fail(int code,String msg, T payload,boolean falg) {
        return new Result<>(code, payload, msg,falg);
    }

    public static <T> Result<T> fail(IResultCode resultCode, String msg) {
        return new Result<>(resultCode, msg);
    }

    public static <T> Result<T> condition(boolean flag) {
        return flag ? success(EvConstant.CommonMessage.DEFAULT_SUCCESS_MESSAGE) : fail(EvConstant.CommonMessage.DEFAULT_FAIL_MESSAGE);
    }




    @JsonIgnore
    public T getPayload() {

        return data;
    }

    public String getMsg() {

        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}

