package com.project.consulation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: ethan
 * @Description: 客户项目交接报告。咨询完成后由大模型基于完整问答记录生成结构化报告（中英双语），
 *               并渲染为自包含 HTML（report-shell 模板），供 console 报告页、邮件链接与邮件附件复用。
 *               每次重新生成覆盖同一条记录（按 consulNo 唯一）。
 * @Version: 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("consult_report")
public class ConsultReport {

    /** 主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 关联 Consulation.consulNo 的咨询编号，唯一。 */
    private String consulNo;

    /** 大模型输出的结构化报告 JSON（中英双语，含引用编号），保留原始内容便于排查与再渲染。 */
    private String reportJson;

    /** 中文版完整报告 HTML（自包含，可直接浏览/打印/作邮件附件）。 */
    private String htmlZh;

    /** 英文版完整报告 HTML。 */
    private String htmlEn;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String createTime;

    /** 最近重新生成时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String updateTime;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    @Builder.Default
    private Integer dr = 0;
}
