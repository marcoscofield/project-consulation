package com.project.consulation.controller;


import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.project.consulation.common.Result;
import com.project.consulation.compent.InlandCozeService;
import com.project.consulation.compent.OverseaCozeService;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.config.UserContext;
import com.project.consulation.domain.dto.UserDto;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:02
 * @Description: 用户管理
 * @Version: 1.0
 */

@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;
    @Resource
    private InlandCozeService inlandCozeService;
    @Resource
    private OverseaCozeService overseaCozeService;


    //---------------------------------------------------B端接口----------------------------------------------------------------
    @ApiOperation("查询所有公司的分页列表")
    @GetMapping("/companys")
    public Result<Page<CompanyVo>> getCompanyList(@RequestParam(defaultValue = "1") Integer pageNo,
                                                  @RequestParam(defaultValue = "10")Integer pageSize) {
        Page<CompanyVo> page = userService.getCompanyList(pageNo, pageSize);
        return Result.payload(page);
    }

    @ApiOperation("查询指定公司的用户分页列表")
    @GetMapping("/company/user")
    public Result<Page<User>> getCompanyUsers(@RequestParam String companyName,
                                              @RequestParam(defaultValue = "1") Integer pageNo,
                                              @RequestParam(defaultValue = "10") Integer pageSize,
                                              String keyword) {
        Page<User> page = userService.pageList(companyName, pageNo, pageSize,keyword);
        return Result.payload(page);
    }

    @ApiOperation("修改用户状态")
    @PutMapping("/update/status")
    public Result<Boolean> updateUserStatus(@RequestParam Integer id, @RequestParam String status){
        boolean update = userService.update(new LambdaUpdateWrapper<User>().eq(User::getId, id).set(User::getStatus, status));
        return Result.payload(update);
    }

    @ApiOperation("B端添加用户")
    @PostMapping("/add")
    public Result<Integer> addUserBackend(@RequestBody User user){
        return userService.addUserBackend(user);
    }



    @PutMapping("/update")
    @ApiOperation("修改用户信息")
    public Result<Integer> updateUser(@RequestBody User user){
        return userService.updateUser(user);
    }

    //---------------------------------------------------C端接口----------------------------------------------------------------
    @ApiOperation("用户注册")
    @PostMapping("/register")
    @IgnoreAuth
    public Result<Map<String, Object>> register(@RequestBody UserDto userDto) {
        Result<Map<String, Object>> register = userService.register(userDto);
        return register;
    }

    @ApiOperation("用户登录")
    @GetMapping("/login/phone")
    @IgnoreAuth
    public Result<Map<String, Object>> phoneLogin(@RequestParam String phone, @RequestParam String code) {
        return userService.phoneLogin(phone,code);
    }

    @ApiOperation("用户登录")
    @GetMapping("/login/wx")
    @IgnoreAuth
    public Result<Map<String, Object>> wxlogin(@RequestParam String openId) {
        return userService.wxlogin(openId);
    }

    @ApiOperation("获取用户信息")
    @GetMapping("/parse-token")
    public Result<Object> getUserInfo(@RequestParam String token) {
        return userService.getUserInfo(token);
    }

    @ApiOperation("获取国内coze令牌")
    @GetMapping("/coze-token")
    public Result<String> getCozeToken() throws Exception{
        User user = UserContext.getUser();
        String jwtToken = inlandCozeService.generateJwt(user.getUserName(), user.getPhone());
        String accessToken = inlandCozeService.getAccessToken(jwtToken);
        return Result.payload(accessToken);
    }

    @ApiOperation("获取国内coze令牌")
    @GetMapping("/coze-token-oversea")
    public Result<String> getOverSeaCozeToken() throws Exception{
        User user = UserContext.getUser();
        String jwtToken = overseaCozeService.generateJwt(user.getUserName(), user.getPhone());
        String accessToken = overseaCozeService.getAccessToken(jwtToken);
        return Result.payload(accessToken);
    }

    //---------------------------------------------------Coze接口----------------------------------------------------------------
    @ApiOperation("在coze工作流中根据手机号获取用户信息")
    @IgnoreAuth
    @GetMapping("/phone")
    public Result<User> getUserInfoByPhone(@RequestParam String phone) {
        return userService.getUserInfoByPhone(phone);
    }





}
