package com.project.consulation.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.common.Result;
import com.project.consulation.domain.entity.Account;

import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-11 21:30
 * @Description:
 * @Version: 1.0
 */
public interface AccountService extends IService<Account> {

    /**
     * 登录
     *
     * @param username
     * @param password
     * @return
     */
    public Result<Map<String, Object>> login(String username, String password);

}
