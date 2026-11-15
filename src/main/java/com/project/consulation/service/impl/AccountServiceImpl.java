package com.project.consulation.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.common.Result;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.entity.Account;
import com.project.consulation.mapper.AccountMapper;
import com.project.consulation.service.AccountService;
import com.project.consulation.untils.MessageUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-11 21:30
 * @Description:
 * @Version: 1.0
 */
@Service
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account> implements AccountService {

    @Resource
    private AccountMapper accountMapper;

    @Resource
    private JwtTokenService jwtTokenService;

    @Value("${jwt.expire}")
    private long defaultExpireMillis;

    @Override
    public Result<Map<String, Object>> login(String username, String password) {
        Account account = accountMapper.selectOne(new LambdaQueryWrapper<Account>().eq(Account::getUserName, username).eq(Account::getPassword, password).eq(Account::getDr, 0));
        if (account != null) {
            Map<String, Object> claims = new HashMap<>();
            claims.put("userName", account.getUserName());
            //增加一个角色
            claims.put("role", "manager");

            String token = jwtTokenService.generateToken(account.getUserName(), claims);
            //返回给前端的值
            Map<String, Object> hashMap = new HashMap<>();
            hashMap.put("token", "Bearer " + token);
            hashMap.put("user", account.getUserName());
            hashMap.put("expiresIn", defaultExpireMillis);
            return Result.payload(hashMap);
        }
        return Result.fail(MessageUtil.get("auth.badCredentials"));
    }
}
