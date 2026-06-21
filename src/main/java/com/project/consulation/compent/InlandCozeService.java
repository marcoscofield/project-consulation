package com.project.consulation.compent;

import com.alibaba.fastjson.JSONObject;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.*;

/*
 * @Description:  国内版Coze
 * @params:
 * @return:
 * @Author: Ranhong
 * @date:  2025/9/2 20:10
 */

@Slf4j
@Service
public class InlandCozeService {
    @Value("${coze.client-id}")
    private String clientId;
    @Value("${coze.base-url}")
    private String baseUrl;
    @Value("${coze.public-key-id}")
    private String publicKeyId;
    @Value("${coze.private-key-file-path}")
    private String privateKeyFilePath;

    private final OkHttpClient client = new OkHttpClient();


    /**
     * 生成 JWT
     */
    public String generateJwt(String userName, String userPhone) {
        String privateKeyContent = "";
        ClassPathResource resource = new ClassPathResource(privateKeyFilePath);
        try (
                InputStream inputStream = resource.getInputStream();
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()
        ) {
            // 读取 InputStream 内容
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }
            // 转换为字符串（假设是 UTF-8 编码）
            privateKeyContent = new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8);

            // 清理PEM头尾和所有空白字符
            String cleanedPrivateKey = privateKeyContent.
                    replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");

            // 验证清理后的字符串是否为有效的Base64
            if (!cleanedPrivateKey.matches("^[A-Za-z0-9+/]*={0,2}$")) {
                log.error("私钥内容不是有效的Base64格式");
                return "私钥格式错误";
            }


            byte[] decoded = Base64.getDecoder().decode(cleanedPrivateKey);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decoded);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            PrivateKey privateKey = kf.generatePrivate(keySpec);

            // 2. 构造 payload
            long now = Instant.now().getEpochSecond();
            long exp = now + 86400; // 有效期秒

            Map<String, Object> claims = new HashMap<>();
            claims.put("iss", clientId);
            claims.put("aud", baseUrl);
            claims.put("iat", now);
            claims.put("exp", exp);
            claims.put("jti", UUID.randomUUID().toString());
            claims.put("session_name", userPhone);

            Map<String, Object> deviceInfo = new HashMap<>();
            deviceInfo.put("device_id", userPhone);

            Map<String, Object> sessionContext = new HashMap<>();
            sessionContext.put("device_info", deviceInfo);

            //claims.put("session_context", sessionContext);

            // 3. 自定义 header
            Map<String, Object> header = new HashMap<>();
            header.put("alg", "RS256");
            header.put("typ", "JWT");
            header.put("kid", publicKeyId);

            // 4. 生成 JWT
            String jwt = Jwts.builder()
                    .setHeader(header)
                    .setClaims(claims)
                    .signWith(privateKey, SignatureAlgorithm.RS256)
                    .compact();
            log.info("COZE  Generated JWT:{}", jwt);
            return jwt;
        } catch (Exception e) {
            log.error("生成JWT失败：{}", e);
        }

        return null;
    }

    /**
     * 换取 access_token
     */
    public String getAccessToken(String jwtToken) throws IOException {
        String url = "https://"+baseUrl+"/api/permission/oauth2/token";
        JSONObject body = new JSONObject();
        body.put("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
        body.put("duration_seconds", 86399);

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + jwtToken).header("Content-Type", "application/json")
                .post(RequestBody.create(body.toJSONString(), MediaType.get("application/json")))
                .build();

        try (Response response = client.newCall(request).execute()) {
            String result = response.body().string();
            log.info("获取 token 响应: " + result);
            if (!response.isSuccessful()) throw new IOException("获取 token 失败: " + response);
            JSONObject res = JSONObject.parseObject(result);
            return res.getString("access_token");
        }
    }

    /**
     * 创建会话
     */
    public String createConversation(String accessToken, String subject, String botId) throws IOException {
        String url = "https://api.coze.cn/v1/conversation/create";

        JSONObject data = new JSONObject();
        data.put("bot_id", botId);
        data.put("messages", new Object[]{
                new JSONObject()
                        .fluentPut("role", "user")
                        .fluentPut("type", "question")
                        .fluentPut("content_type", "text")
                        .fluentPut("content", subject)
        });

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create(data.toJSONString(), MediaType.get("application/json")))
                .build();

        try (Response response = client.newCall(request).execute()) {
            JSONObject res = JSONObject.parseObject(response.body().string());
            return res.getJSONObject("data").getString("id");
        }
    }

    /**
     * 对话
     */
    public JSONObject chatWithBot(String accessToken, String conversationId,
                                  String botId, String userId, String userInput) throws IOException {
        String url = "https://api.coze.cn/v3/chat?conversation_id=" + conversationId;

        JSONObject data = new JSONObject();
        data.put("bot_id", botId);
        data.put("user_id", userId);
        data.put("stream", true);
        data.put("auto_save_history", true);
        data.put("additional_messages", new Object[]{
                new JSONObject()
                        .fluentPut("role", "user")
                        .fluentPut("content", userInput)
                        .fluentPut("content_type", "text")
        });

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create(data.toJSONString(), MediaType.get("application/json")))
                .build();

        try (Response response = client.newCall(request).execute()) {
            return JSONObject.parseObject(response.body().string());
        }
    }

    /**
     * 查看会话列表
     */
    public JSONObject getConversations(String accessToken, String botId, int pageNum, int pageSize) throws IOException {
        String url = String.format("https://api.coze.cn/v1/conversations?bot_id=%s&page_num=%d&page_size=%d",
                botId, pageNum, pageSize);

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            return JSONObject.parseObject(response.body().string());
        }
    }

    /**
     * 查看消息列表
     */
    public JSONObject getConversationMessageList(String accessToken, String conversationId) throws IOException {
        String url = "https://api.coze.cn/v1/conversation/message/list?conversation_id=" + conversationId;

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            return JSONObject.parseObject(response.body().string());
        }
    }

    /**
     * 调用 workflow
     */
    public JSONObject runWorkflow(String accessToken, String workflowId, String userInput) throws IOException {
        String url = "https://api.coze.cn/v1/workflow/run";

        JSONObject data = new JSONObject();
        data.put("workflow_id", workflowId);
        JSONObject params = new JSONObject();
        params.put("CONVERSATION_NAME", "Default");
        params.put("USER_INPUT", userInput);
        data.put("parameters", params);

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create(data.toJSONString(), MediaType.get("application/json")))
                .build();

        try (Response response = client.newCall(request).execute()) {
            return JSONObject.parseObject(response.body().string());
        }
    }
}
