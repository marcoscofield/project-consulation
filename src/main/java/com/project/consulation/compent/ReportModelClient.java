package com.project.consulation.compent;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.project.consulation.domain.entity.NotifyConfig;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @Author: ethan
 * @Description: OpenAI 兼容 /chat/completions 调用组件（供交接报告生成使用）。
 *               base-url/api-key/model 从 notify_config 读取；不传 temperature（gpt-5 系推理模型仅支持默认值 1）；
 *               带 response_format=json_object，不支持时自动降级重试；返回解析后的 JSON，失败返回 null。
 * @Version: 1.0
 */
@Component
@Slf4j
public class ReportModelClient {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    /** 调用 OpenAI 兼容端点，返回解析后的 JSON；失败返回 null。 */
    public JSONObject callModel(NotifyConfig config, String systemPrompt, String userPrompt) {
        String url = StringUtils.removeEnd(config.getModelBaseUrl().trim(), "/") + "/chat/completions";
        String content = requestOnce(config, url, systemPrompt, userPrompt, true);
        if (content == null) {
            log.info("带 response_format 调用失败，降级重试: url={}", url);
            content = requestOnce(config, url, systemPrompt, userPrompt, false);
        }
        if (StringUtils.isBlank(content)) {
            return null;
        }
        String text = content.trim()
                .replaceAll("^(?:```(?:json)?\\s*)", "")
                .replaceAll("\\s*```$", "");
        try {
            return JSONObject.parseObject(text);
        } catch (Exception e) {
            log.error("模型返回内容不是合法 JSON: content={}", StringUtils.abbreviate(content, 2000), e);
            return null;
        }
    }

    private String requestOnce(NotifyConfig config, String url, String systemPrompt, String userPrompt, boolean withJsonFormat) {
        try {
            JSONObject body = new JSONObject();
            body.put("model", config.getModelName());
            JSONArray messages = new JSONArray();
            messages.add(new JSONObject().fluentPut("role", "system").fluentPut("content", systemPrompt));
            messages.add(new JSONObject().fluentPut("role", "user").fluentPut("content", userPrompt));
            body.put("messages", messages);
            if (withJsonFormat) {
                body.put("response_format", new JSONObject().fluentPut("type", "json_object"));
            }

            Request request = new Request.Builder()
                    .url(url)
                    .post(RequestBody.create(body.toJSONString(), JSON_MEDIA_TYPE))
                    .addHeader("Authorization", "Bearer " + config.getModelApiKey())
                    .addHeader("Content-Type", "application/json")
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = response.body() == null ? "" : response.body().string();
                if (!response.isSuccessful()) {
                    log.error("模型端点返回错误: code={}, body={}", response.code(),
                            StringUtils.abbreviate(responseBody, 500));
                    return null;
                }
                JSONObject json = JSONObject.parseObject(responseBody);
                JSONArray choices = json.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    log.error("模型返回无 choices: body={}", StringUtils.abbreviate(responseBody, 500));
                    return null;
                }
                JSONObject message = choices.getJSONObject(0).getJSONObject("message");
                return message == null ? null : message.getString("content");
            }
        } catch (Exception e) {
            log.error("调用模型端点异常: url={}", url, e);
            return null;
        }
    }
}
