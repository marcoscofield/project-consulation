package com.project.consulation.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.project.consulation.domain.entity.NotifyConfig;
import com.project.consulation.mapper.NotifyConfigMapper;
import com.project.consulation.service.NotifyConfigService;
import com.project.consulation.untils.TimeUntil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.activation.DataHandler;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * @Author: ethan
 * @Description: 通知配置 Service 实现。SMTP 发送模式复用 VerifyServiceImpl 的 javax.mail 方案，
 *               465 端口使用 SSL SocketFactory，其余端口使用 STARTTLS。
 * @Version: 1.0
 */
@Service
@Slf4j
public class NotifyConfigServiceImpl implements NotifyConfigService {

    @Resource
    private NotifyConfigMapper notifyConfigMapper;

    @Override
    public NotifyConfig getConfig() {
        return notifyConfigMapper.selectOne(new LambdaQueryWrapper<NotifyConfig>()
                .eq(NotifyConfig::getDr, 0)
                .orderByDesc(NotifyConfig::getId)
                .last("limit 1"));
    }

    @Override
    public NotifyConfig saveConfig(NotifyConfig config) {
        if (config == null) {
            return null;
        }
        NotifyConfig existing = getConfig();
        config.setUpdateTime(TimeUntil.now());
        if (existing == null) {
            config.setId(null);
            config.setCreateTime(TimeUntil.now());
            if (config.getDr() == null) {
                config.setDr(0);
            }
            notifyConfigMapper.insert(config);
            log.info("新增通知配置: id={}", config.getId());
            return config;
        }
        config.setId(existing.getId());
        config.setCreateTime(existing.getCreateTime());
        notifyConfigMapper.updateById(config);
        log.info("更新通知配置: id={}", existing.getId());
        return config;
    }

    @Override
    public void sendMail(NotifyConfig config, List<String> toList, String subject, String html) throws Exception {
        sendMail(config, toList, subject, html, null, null);
    }

    @Override
    public void sendMail(NotifyConfig config, List<String> toList, String subject, String html,
                         String attachmentName, byte[] attachmentBytes) throws Exception {
        if (config == null || StringUtils.isBlank(config.getSmtpServer()) || config.getSmtpPort() == null
                || StringUtils.isBlank(config.getSmtpUsername()) || StringUtils.isBlank(config.getSmtpPassword())) {
            throw new IllegalStateException("SMTP 配置不完整，请先在邮箱配置中完善发件信息");
        }
        if (toList == null || toList.isEmpty()) {
            throw new IllegalStateException("收件人列表为空");
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", config.getSmtpServer());
        props.put("mail.smtp.port", String.valueOf(config.getSmtpPort()));
        props.put("mail.smtp.auth", "true");
        // 附件中文文件名按 RFC2047/RFC2231 标准编码（单段），避免 JavaMail 默认的
        // filename*0/*1 断段把编码词截断导致手机客户端无法解析附件名
        props.put("mail.mime.encodefilename", "true");
        if (config.getSmtpPort() == 465) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.socketFactory.port", String.valueOf(config.getSmtpPort()));
        } else {
            props.put("mail.smtp.starttls.enable", "true");
        }

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.getSmtpUsername(), config.getSmtpPassword());
            }
        });

        MimeMessage message = new MimeMessage(session);
        String senderName = StringUtils.isNotBlank(config.getSenderName()) ? config.getSenderName() : config.getSmtpUsername();
        message.setFrom(new InternetAddress(config.getSmtpUsername(), senderName, "UTF-8"));
        for (String to : toList) {
            message.addRecipient(Message.RecipientType.TO, new InternetAddress(to));
        }
        message.setSubject(subject, "UTF-8");
        if (attachmentBytes != null && attachmentBytes.length > 0 && StringUtils.isNotBlank(attachmentName)) {
            MimeMultipart multipart = new MimeMultipart();
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(html, "text/html;charset=UTF-8");
            multipart.addBodyPart(htmlPart);
            MimeBodyPart attachPart = new MimeBodyPart();
            attachPart.setDataHandler(new DataHandler(new ByteArrayDataSource(attachmentBytes, "text/html; charset=UTF-8")));
            // 原始文件名交给 JavaMail 按 encodefilename 属性标准编码；base64 传输比 quoted-printable 对多字节内容更稳
            attachPart.setFileName(attachmentName);
            attachPart.setHeader("Content-Transfer-Encoding", "base64");
            multipart.addBodyPart(attachPart);
            message.setContent(multipart);
        } else {
            message.setContent(html, "text/html;charset=UTF-8");
        }
        Transport.send(message);
        log.info("邮件发送完成: to={}, subject={}, attachment={}", toList, subject,
                attachmentBytes == null ? "无" : attachmentName);
    }

    @Override
    public void sendTestMail(String toEmail) throws Exception {
        NotifyConfig config = getConfig();
        if (config == null) {
            throw new IllegalStateException("尚未保存邮箱配置");
        }
        List<String> toList = StringUtils.isNotBlank(toEmail)
                ? java.util.Collections.singletonList(toEmail.trim())
                : parseReceivers(config);
        String html = "<p>这是一封来自咨询管理系统的测试邮件。</p>"
                + "<p>如果你收到本邮件，说明 SMTP 发件配置已生效。</p>"
                + "<p>发送时间：" + TimeUntil.now() + "</p>";
        sendMail(config, toList, "【咨询管理系统】邮箱配置测试邮件", html);
    }

    @Override
    public List<String> parseReceivers(NotifyConfig config) {
        if (config == null || StringUtils.isBlank(config.getReceiverEmails())) {
            return new ArrayList<>();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String item : config.getReceiverEmails().split("[,;，；\\s]+")) {
            if (StringUtils.isNotBlank(item)) {
                result.add(item.trim());
            }
        }
        return new ArrayList<>(result);
    }

}
