package com.project.consulation.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-11 21:25
 * @Description: B 端后台登录账号。该实体仅用于管理端认证，不承载 C 端客户用户信息。
 * @Version: 1.0
 */
@Data
@Builder
@TableName("account")
public class Account {

    /** 后台账号主键，数据库自增。 */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 后台登录用户名。 */
    private String userName;

    /** 后台登录密码；当前代码按明文比对，生产环境建议迁移为哈希存储。 */
    private String password;

    /** 逻辑删除标识：0 表示正常，1 表示删除或停用。 */
    private Integer dr;

}
