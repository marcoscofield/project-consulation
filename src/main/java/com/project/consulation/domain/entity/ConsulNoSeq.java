package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-26 20:23
 * @Description: 咨询编号序列表。每天维护一条独立序号，用于生成 C + yyyyMMdd + 六位流水号格式的咨询编号。
 * @Version: 1.0
 */
@Data
@TableName("consul_no_seq")
public class ConsulNoSeq {

    /** 编号日期 yyyyMMdd，也是该序列表的业务主键。 */
    @TableId(value = "seq_date", type = IdType.INPUT)
    private String seqDate;

    /** 当前日期已生成的最大咨询流水号。 */
    private Integer seqValue;
}
