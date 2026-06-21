package com.project.consulation.controller;

import com.alibaba.fastjson.JSONObject;
import com.project.consulation.common.Result;
import com.project.consulation.compent.WeChatOAuthService;
import com.project.consulation.config.IgnoreAuth;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@RestController
@RequestMapping("/wx")
public class WeChatAuthController {

    @Resource
    private  WeChatOAuthService weChatOAuthService;


    /**
     * 第一步：引导用户跳转微信授权页
     */
    @GetMapping("/login")
    @IgnoreAuth
    public void login(HttpServletResponse response) throws IOException {
        String redirectUri = "http://324w04c436.goho.co/wx/callback";
        String url = weChatOAuthService.buildAuthorizeUrl(redirectUri, "snsapi_userinfo", "123");
        response.sendRedirect(url);
    }

    /**
     * 第二步：微信回调，获取用户信息
     */
    @GetMapping("/callback")
    @IgnoreAuth
    public Result<JSONObject> callback(@RequestParam("code") String code,
                                       @RequestParam("state") String state) throws IOException {
        JSONObject tokenInfo = weChatOAuthService.getAccessToken(code);
        String accessToken = tokenInfo.getString("access_token");
        String openId = tokenInfo.getString("openid");
        return Result.payload(weChatOAuthService.getUserInfo(accessToken, openId));
    }
}
