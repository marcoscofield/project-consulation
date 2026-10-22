package com.project.consulation.compent;


import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.dysmsapi20170525.Client;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-30 10:30
 * @Description: 阿里云短信发送的实现
 * @Version: 2.0
 *
 * 免密钥改造（2.0）：不再注入长期 AccessKey（旧 Key 因泄露被阿里云封禁，且 RAM 要求
 * 6 个月轮换、运维成本高）。改用阿里云 Credentials 默认凭据链：
 *   环境变量 ALIBABA_CLOUD_ACCESS_KEY_ID/SECRET → 配置文件 → ECS 实例 RAM 角色。
 * 生产 ECS（47.84.32.90）已绑定 SMSAPI 实例角色，SDK 自动经实例元数据服务获取并
 * 周期性刷新 STS 临时凭据；本地开发如需调试可设置上述环境变量兜底。
 */
@Slf4j
@Service
public class AliyunSmsService {

    @Value("${sms.sign-name}")
    private String signName;
    @Value("${sms.template-code}")
    private String templateCode;

    /**
     * dysmsapi Client 单例。凭据客户端内部缓存 STS 临时凭据并在过期前自动刷新，
     * 不可每次发送都新建（否则每次都请求实例元数据服务）。
     */
    private Client smsClient;

    /**
     * 凭据装配：生产环境显式走 ECS 实例 RAM 角色（SMSAPI），本地开发设置了
     * ALIBABA_CLOUD_ACCESS_KEY_ID 环境变量时走默认凭据链兜底。
     * 注意：credentials-java 的默认链不会自动启用 EcsRamRoleProvider，
     * 必须显式 type=ecs_ram_role，否则生产环境无凭据可用。
     */
    @PostConstruct
    public void init() throws Exception {
        com.aliyun.credentials.Client credential;
        if (StringUtils.hasText(System.getenv("ALIBABA_CLOUD_ACCESS_KEY_ID"))) {
            credential = new com.aliyun.credentials.Client();
            log.info("阿里云短信客户端初始化：检测到环境变量 AccessKey，使用默认凭据链（本地开发模式）");
        } else {
            com.aliyun.credentials.models.Config credConfig = new com.aliyun.credentials.models.Config();
            credConfig.setType("ecs_ram_role");
            credConfig.setRoleName("SMSAPI");
            credential = new com.aliyun.credentials.Client(credConfig);
            log.info("阿里云短信客户端初始化：使用 ECS 实例 RAM 角色 SMSAPI（生产免密钥模式）");
        }
        Config config = new Config().setCredential(credential);
        // 配置 Endpoint。中国站请使用dysmsapi.aliyuncs.com
        config.endpoint = "dysmsapi.aliyuncs.com";
        this.smsClient = new Client(config);
        log.info("阿里云短信客户端初始化完成");
    }

    public String sendSms(String phoneNumber, String code) {
        try {
            SendSmsRequest sendSmsRequest = new SendSmsRequest()
                    .setPhoneNumbers(phoneNumber)
                    .setSignName(signName)
                    .setTemplateCode(templateCode)
                    // TemplateParam为序列化后的JSON字符串。其中\"表示转义后的双引号。
                    .setTemplateParam("{\"code\":\"" + code + "\"}");
            SendSmsResponse sendSmsResponse = smsClient.sendSms(sendSmsRequest);
            log.info("发送短信结果：code={}, message={}", sendSmsResponse.body.code, sendSmsResponse.body.message);
            return sendSmsResponse.body.code;
        } catch (Exception e) {
            // 完整打印异常（含 Aliyun TeaException 的 code/message），便于定位配置或风控问题
            log.error("发送短信失败，phone={}", phoneNumber, e);
        }
        return "";
    }

}
