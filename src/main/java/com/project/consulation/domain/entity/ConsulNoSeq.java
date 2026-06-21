package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-26 20:23
 * @Description: 咨询编号序列表。每个用户维护一条独立序号，用于生成 userCode + 三位流水号格式的咨询编号。
 * @Version: 1.0
 */
@Data
@TableName("consul_no_seq")
public class ConsulNoSeq {

    /** 用户编号，也是该序列表的业务主键。 */
    @TableId(value = "user_code", type = IdType.INPUT)
    private String userCode;

    /** 当前用户已生成的最大咨询流水号。 */
    private Integer seqValue;
}
