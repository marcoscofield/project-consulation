package com.project.consulation.service.impl;


import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.project.consulation.common.Result;
import com.project.consulation.domain.dto.EmailDto;
import com.project.consulation.domain.entity.EamilSendLimits;
import com.project.consulation.domain.entity.EmailVerificationCodes;
import com.project.consulation.domain.entity.SmsSendLimits;
import com.project.consulation.domain.entity.SmsVerificationCodes;
import com.project.consulation.domain.vo.VerifyCompanyVo;
import com.project.consulation.mapper.EamilSendLimitsMapper;
import com.project.consulation.mapper.EamilVerificationCodesMapper;
import com.project.consulation.mapper.SmsSendLimitsMapper;
import com.project.consulation.mapper.SmsVerificationCodesMapper;
import com.project.consulation.service.VerifyService;
import com.project.consulation.untils.TimeUntil;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;

import lombok.extern.slf4j.Slf4j;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.util.*;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 18:23
 * @Description: 验证Service
 * @Version: 1.0
 */
@Service
@Slf4j
@Transactional(rollbackFor = Exception.class)
public class VerifyServiceImpl implements VerifyService {

    @Value("${verify-company.url}")
    private String url;
    @Value("${verify-company.appcode}")
    private String appcode;
    @Value("${email.smtp-server}")
    public String smtpServer;
    @Value("${email.smtp-port}")
    public int smtpPort;
    @Value("${email.smtp-username}")
    public String smtpUsername;
    @Value("${email.smtp-password}")
    public String smtpPassword;

    @Resource
    private SmsVerificationCodesMapper smsVerificationCodesMapper;
    @Resource
    private SmsSendLimitsMapper smsSendLimitsMapper;
    @Resource
    private EamilVerificationCodesMapper eamilVerificationCodesMapper;
    @Resource
    private EamilSendLimitsMapper eamilSendLimitsMapper;


    private final OkHttpClient client = new OkHttpClient();

    @Override
    public List<VerifyCompanyVo> getVerifyCompanyList(String companyName) {
        OkHttpClient client = new OkHttpClient();

        // 拼接 URL + query 参数
        HttpUrl httpUrl = HttpUrl.parse(url).newBuilder()
                .addQueryParameter("key", companyName)
                .build();

        // 构建请求
        Request request = new Request.Builder()
                .url(httpUrl)
                .get()
                .addHeader("Authorization", "APPCODE " + appcode)
                .build();

        // 发送请求
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("请求失败, code: " + response.code());
            }
            // 输出响应
            String result = response.body().string();
            log.info("调用接口查询公司列表:{}", result);
            JSONObject jsonObject = JSONObject.parseObject(result);
            if (jsonObject.getInteger("ok") == 1) {
                return JSONObject.parseArray(jsonObject.getString("data"), VerifyCompanyVo.class);
            }
            return Collections.emptyList();
        } catch (IOException e) {
            e.printStackTrace();
        }

        return Collections.emptyList();
    }

    @Override
    public boolean checkSmsSendLimit(String phoneNumber) {
        int maxAttemptsPerMinute = 2;
        String currentTime = TimeUntil.now();
        String oneMinuteAgo = TimeUntil.nowMinusMinutes(1);
        // 删除过期记录
        smsVerificationCodesMapper.deleteExperied(phoneNumber, oneMinuteAgo);
        // 查询数量
        int count = smsVerificationCodesMapper.getCount(phoneNumber);
        if (count >= maxAttemptsPerMinute) {
            return false; // 超出限制
        }
        // 插入记录
        SmsSendLimits sendLimits = SmsSendLimits.builder().phoneNumber(phoneNumber).sendAt(currentTime).build();
        smsSendLimitsMapper.insert(sendLimits);
        return true;
    }

    @Override
    public void insertSmsVerificationCode(String phoneNumber, String code, String currentTime, String expiredAt) {
        smsVerificationCodesMapper.insertSmsValues(phoneNumber, code, currentTime, expiredAt);
    }

    @Override
    public Map getSmsVerificationCode(String phoneNumber) {
        SmsVerificationCodes smsVerificationCode = smsVerificationCodesMapper.selectOne(new LambdaQueryWrapper<SmsVerificationCodes>().eq(SmsVerificationCodes::getPhoneNumber, phoneNumber));
        Map<String, String> map = new HashMap<>();
        if (smsVerificationCode != null) {
            map.put("code", smsVerificationCode.getCode());
            map.put("expired_at", smsVerificationCode.getExpiredAt());
        }
        return map;
    }

    @Override
    public void deleteSmsVerificationCode(String phoneNumber) {
        smsVerificationCodesMapper.delete(new LambdaQueryWrapper<SmsVerificationCodes>().eq(SmsVerificationCodes::getPhoneNumber, phoneNumber));
    }

    @Override
    public boolean checkEmailSendLimit(String email) {
        int maxAttemptsPerMinute = 3;
        String currentTime = TimeUntil.now();
        String oneMinuteAgo = TimeUntil.nowMinusMinutes(1);

        // 删除过期记录
        eamilVerificationCodesMapper.deleteExperied(email, oneMinuteAgo);

        // 查询数量
        Integer count = eamilVerificationCodesMapper.getCount(email);

        if (count >= maxAttemptsPerMinute) {
            return false; // 超出限制
        }

        // 插入记录
        EamilSendLimits sendLimits = EamilSendLimits.builder().email(email).sendAt(currentTime).build();
        eamilSendLimitsMapper.insert(sendLimits);
        return true;
    }

    /**
     * 发送邮件
     */
    public boolean sendEmailVerification(String toEmail, String code) {
        Map<String, Object> result = new HashMap<>();

        String subject = "验证码";
        String body = "您的验证码是 " + code;

        Properties props = new Properties();
        props.put("mail.smtp.host", smtpServer);
        props.put("mail.smtp.port", String.valueOf(smtpPort));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true"); // TLS

        Session session = Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUsername, smtpPassword);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(smtpUsername));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            message.setText(body);

            Transport.send(message);

            return true;
        } catch (Exception e) {
            log.error("邮件发送失败: " + e);
        }
        return false;
    }

    /**
     * 插入验证码
     */
    public void insertEmailVerificationCode(String email, String code,
                                            String currentTime, String expiredAt) {

        eamilVerificationCodesMapper.insertEmailValues(email, code, currentTime, expiredAt);
    }

    /**
     * 查询验证码
     */
    public Map<String, Object> getEmailVerificationCode(String email) {

        EmailVerificationCodes verificationCodes = eamilVerificationCodesMapper.selectOne(new LambdaQueryWrapper<EmailVerificationCodes>().eq(EmailVerificationCodes::getEmail, email));

        Map<String, Object> data = null;
        if (verificationCodes != null) {
            data = new HashMap<>();
            data.put("code", verificationCodes.getCode());
            data.put("expired_at", verificationCodes.getExpiredAt());
        }

        return data;
    }

    /**
     * 删除验证码
     */
    public void deleteEmailVerificationCode(String email) {
        eamilVerificationCodesMapper.delete(new LambdaQueryWrapper<EmailVerificationCodes>().eq(EmailVerificationCodes::getEmail, email));
    }

    @Override
    public Result<String> sendEmail(EmailDto dto) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.host", smtpServer);
        props.put("mail.smtp.port", smtpPort);
        // 开启 SSL
        if (smtpPort == 465) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.ssl.trust", smtpServer);
        } else if (smtpPort == 587) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        }

        // 创建 Session
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUsername, smtpPassword);
            }
        });
        //邮件接人的转换
        String toEmails = String.join(",", dto.getToEmail());

        try {
            // 构建邮件
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(smtpUsername));
            message.setRecipients(
                    Message.RecipientType.TO,
                    InternetAddress.parse(toEmails) // 收件人
            );
            message.setSubject(dto.getSubject());
            MutableDataSet options = new MutableDataSet();
            Parser parser = Parser.builder(options).build();
            HtmlRenderer renderer = HtmlRenderer.builder(options).build();
            String content = dto.getContent().replace("\\n", "<br/>");
            Node document = parser.parse(content);

            String html = renderer.render(document); // 转成HTML
            html =html.replaceAll("<br>","<br/>");

            html = "<html><head><style>"
                    + "body { font-family: Arial, sans-serif; line-height:1.6; }"
                    + "ul, ol { margin: 0 0 1em 1.5em; }"
                    + "li { margin-bottom: 0.5em; }"
                    + "p { margin: 0 0 1em; }"
                    + "</style></head><body>"
                    + html
                    + "</body></html>";
            message.setContent(html, "text/html; charset=UTF-8");

            // 发送
            Transport.send(message);

            log.info("邮件发送成功！主题: {}  内容: {}", dto.getSubject(), content);
            return Result.success("邮件发送成功！");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return Result.fail("邮件发送失败！");
    }


}
