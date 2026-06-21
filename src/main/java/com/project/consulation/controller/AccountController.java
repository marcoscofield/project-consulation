package com.project.consulation.controller;


import com.project.consulation.common.Result;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.service.AccountService;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-11 21:28
 * @Description:
 * @Version: 1.0
 */
@RequestMapping("/account")
@RestController
public class AccountController {

    @Resource
    private AccountService accountService;

    @GetMapping("/login")
    @ApiOperation("b端用户登录")
    @IgnoreAuth
    public Result<Map<String, Object>> login(@RequestParam String username, @RequestParam String password){
        return accountService.login(username, password);
    }
}
