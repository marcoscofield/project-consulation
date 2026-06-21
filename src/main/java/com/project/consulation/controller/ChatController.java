package com.project.consulation.controller;


import com.alibaba.fastjson.JSONObject;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.domain.dto.ChatModel;
import com.project.consulation.domain.entity.GenerateQuestion;
import com.project.consulation.service.GenerateQuestionService;
import com.project.consulation.untils.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-22 19:11
 * @Description:
 * @Version: 1.0
 */
@RestController
@RequestMapping("/chat-message")
@Slf4j
public class ChatController {


    @Value("${openai.api-key}")
    private String apiKey;
    @Value("${proxy.host}")
    private String proxyHost;
    @Value("${proxy.port}")
    private String proxyPort;

    @Resource
    private GenerateQuestionService generateQuestionService;

    /**
     * ChatClient 简单调用
     */
    @IgnoreAuth
    @GetMapping("/gpt")
    public void getChatMessage(@RequestParam(value = "query") String query) {
        System.setProperty("https.proxyHost", proxyHost);
        System.setProperty("https.proxyPort", proxyPort);
        System.setProperty("https.protocols", "TLSv1.2");

        try {
            String url = "https://api.openai.com/v1/responses";

            // 请求头
            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", "application/json");
            headers.put("Authorization", "Bearer " + apiKey);

            Map<String, String> map = new HashMap<>();
            map.put("type", "web_search");
            ArrayList<Map<String, String>> list = new ArrayList<>();
            list.add(map);
            ChatModel chatModel = ChatModel.builder().model("gpt-5").tools(list).input(query).build();

            // 请求体
            String jsonBody = JSONObject.toJSONString(chatModel);

            HttpUtil.HttpResponse response = HttpUtil.post(url, jsonBody, headers);
            log.info("返回结果：{}", response);

        } catch (Exception e) {
            log.error("请求异常：{}", e);
        }
    }


    @GetMapping("/lists/type")
    @IgnoreAuth
    public List<GenerateQuestion> getListByConsulNoAndType(@RequestParam String consulNo,@RequestParam String  type) {
        return generateQuestionService.getListByConsulNoAndType(consulNo,type);
    }

}
