package com.project.consulation.compent;


import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.dysmsapi20170525.Client;
import com.project.consulation.config.IgnoreAuth;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-30 10:30
 * @Description: 阿里云短信发送的实现
 * @Version: 1.0
 */
@Slf4j
@Service
public class AliyunSmsService {

    @Value("${aliyun.alibaba-cloud-aceess-key-id}")
    private String accessKeyId;
    @Value("${aliyun.alibaba-cloud-access-key-secret}")
    private String accessKeySecret;
    @Value("${sms.sign-name}")
    private String signName;
    @Value("${sms.template-code}")
    private String templateCode;







    public String sendSms(String phoneNumber, String code) {
        try {
            Config config = new Config()
                    // 配置 AccessKey ID，请确保代码运行环境配置了环境变量 ALIBABA_CLOUD_ACCESS_KEY_ID。
                    .setAccessKeyId(accessKeyId)
                    // 配置 AccessKey Secret，请确保代码运行环境配置了环境变量 ALIBABA_CLOUD_ACCESS_KEY_SECRET。
                    .setAccessKeySecret(accessKeySecret);
            // System.getenv()方法表示获取系统环境变量，不要直接在getenv()中填入AccessKey信息。

            // 配置 Endpoint。中国站请使用dysmsapi.aliyuncs.com
            config.endpoint = "dysmsapi.aliyuncs.com";
           Client clientInfo = new Client(config);

            SendSmsRequest sendSmsRequest = new SendSmsRequest()
                    .setPhoneNumbers(phoneNumber)
                    .setSignName(signName)
                    .setTemplateCode(templateCode)
                    // TemplateParam为序列化后的JSON字符串。其中\"表示转义后的双引号。
                    .setTemplateParam("{\"code\":\"" + code + "\"}");
            SendSmsResponse sendSmsResponse = clientInfo.sendSms(sendSmsRequest);
            log.info("发送短信结果：{}", sendSmsResponse.body.code);
            return sendSmsResponse.body.code;
        } catch (Exception e) {
            log.error("发送短信失败：{}", e);
        }
        return "";
    }

}