package com.project.consulation.domain.dto;


import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 21:17
 * @Description: User
 * @Version: 1.0
 */
@Data
public class UserDto {

    private String userName;

    private String companyName;

    private String phone;

    private String email;

    private String position;

    // 微信登录获取的openId
    private String openId;
}
