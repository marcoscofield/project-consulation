package com.project.consulation.compent;

import com.project.consulation.untils.MessageUtil;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;

@Slf4j
@Service
public class WeChatOAuthService {
    @Value("${wechat.appId}")
    private  String appId;
    @Value("${wechat.secret}")
    private  String secret;
    private final OkHttpClient client = new OkHttpClient();



    /**
     * 生成微信授权登录链接
     * @param redirectUri 授权回调地址
     * @param scope 授权作用域 snsapi_base / snsapi_userinfo
     * @param state 自定义参数
     */
    public String buildAuthorizeUrl(String redirectUri, String scope, String state) {
        try {
            String encodeRedirect = URLEncoder.encode(redirectUri, "UTF-8");
            return "https://open.weixin.qq.com/connect/oauth2/authorize?appid=" + appId
                    + "&redirect_uri=" + encodeRedirect
                    + "&response_type=code"
                    + "&scope=" + scope
                    + "&state=" + state + "#wechat_redirect";
        } catch (Exception e) {
            throw new RuntimeException(MessageUtil.get("wechat.authUrlFailed"), e);
        }
    }

    /**
     * 根据 code 换取 access_token
     */
    public JSONObject getAccessToken(String code) throws IOException {
        HttpUrl url = HttpUrl.parse("https://api.weixin.qq.com/sns/oauth2/access_token").newBuilder()
                .addQueryParameter("appid", appId)
                .addQueryParameter("secret", secret)
                .addQueryParameter("code", code)
                .addQueryParameter("grant_type", "authorization_code")
                .build();

        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            String body = response.body().string();
            log.info("获取 access_token 响应: {}", body);
            return JSONObject.parseObject(body);
        }
    }

    /**
     * 拉取用户信息 (scope=snsapi_userinfo 时可用)
     */
    public JSONObject getUserInfo(String accessToken, String openId) throws IOException {
        HttpUrl url = HttpUrl.parse("https://api.weixin.qq.com/sns/userinfo").newBuilder()
                .addQueryParameter("access_token", accessToken)
                .addQueryParameter("openid", openId)
                .addQueryParameter("lang", "zh_CN")
                .build();

        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            String body = response.body().string();
            log.info("获取用户信息 响应: {}", body);
            return JSONObject.parseObject(body);
        }
    }
}
