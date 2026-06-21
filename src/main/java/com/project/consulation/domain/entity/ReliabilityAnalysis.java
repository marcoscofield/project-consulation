package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:28
 * @Description: 可靠度分析结果。保存 Coze 或大模型对一次咨询的结构化/文本化可靠度评估。
 * @Version: 1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TableName("reliability_analysis")
public class ReliabilityAnalysis {

    /** 可靠度分析主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 关联 Consulation.consulNo 的咨询编号。 */
    private String consulNo;


    /** 可靠度分析详情，可能是普通文本，也可能是 markdown 代码块包裹的 JSON。 */
    private String detail;








}
