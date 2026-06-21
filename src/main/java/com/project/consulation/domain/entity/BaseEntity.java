package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-24 20:41
 * @Description: 通用基础字段定义。当前业务实体尚未继承该类，保留给后续统一主键、删除标识和创建时间使用。
 * @Version: 1.0
 */
@TableName("base_entity")
public class BaseEntity {

    /** 通用自增主键。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 逻辑删除标识：0 表示正常，1 表示删除。 */
    private Integer dr;

    /** 记录创建时间，项目当前统一使用 yyyy-MM-dd HH:mm:ss 格式字符串。 */
    private String createTime;

}
