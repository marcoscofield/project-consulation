package com.project.consulation.untils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
public class HttpUtil {

    public static class HttpResponse {
        private final int statusCode;
        private final String body;

        public HttpResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getBody() {
            return body;
        }

        @Override
        public String toString() {
            return "Status: " + statusCode + "\nBody: " + body;
        }
    }

    /**
     * 发送 HTTP 请求
     * @param method  GET / POST / PUT / DELETE
     * @param urlStr  请求地址
     * @param headers 请求头
     * @param body    请求体 (仅 POST/PUT 用)，传 null 表示没有 body
     */
    public static HttpResponse request(String method, String urlStr,
                                       Map<String, String> headers,
                                       String body) throws IOException {
        System.out.println("开始请求: " + urlStr + " 方法: " + method);

        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod(method);
        conn.setDoInput(true);
        conn.setConnectTimeout(120000); // 30秒连接超时
        conn.setReadTimeout(120000);    // 60秒读取超时


        // 设置请求头
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                conn.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }

        // 写请求体
        if (body != null && ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method))) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
                System.out.println("请求体已发送");
            }
        }

        // 读取返回
        int status = conn.getResponseCode();
        System.out.println("响应状态码: " + status);

        InputStream inputStream = (status < HttpURLConnection.HTTP_BAD_REQUEST)
                ? conn.getInputStream()
                : conn.getErrorStream();

        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line).append("\n");
            }
        }


        String result=response.toString().trim();

        log.info("返回的原始数据：{}",result);


        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(result);

        // 找到 output[3].content[0].text
        for (JsonNode outputNode : root.get("output")) {
            if (outputNode.has("type") && "message".equals(outputNode.get("type").asText())) {
                JsonNode contentArray = outputNode.get("content");
                if (contentArray.isArray()) {
                    for (JsonNode content : contentArray) {
                        if (content.has("type") && "output_text".equals(content.get("type").asText())) {
                            String text = content.get("text").asText();
                            log.info("返回的text：{}",text);
                            return new HttpResponse(status,text);
                        }
                    }
                }
            }
        }
        return null;
    }


    // 便捷方法
    public static HttpResponse get(String url, Map<String, String> headers) throws IOException {
        return request("GET", url, headers, null);
    }

    public static HttpResponse post(String url, String body, Map<String, String> headers) throws IOException {
        return request("POST", url, headers, body);
    }

    public static HttpResponse put(String url, String body, Map<String, String> headers) throws IOException {
        return request("PUT", url, headers, body);
    }

    public static HttpResponse delete(String url, Map<String, String> headers) throws IOException {
        return request("DELETE", url, headers, null);
    }
}
