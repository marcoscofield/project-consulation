package com.project.consulation.controller;


import com.project.consulation.common.Result;
import com.project.consulation.domain.entity.NotifyConfig;
import com.project.consulation.service.ConsultReportService;
import com.project.consulation.service.ConsultSummaryService;
import com.project.consulation.service.NotifyConfigService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @Author: ethan
 * @Description: B 端通知配置管理：咨询完成通知邮件（SMTP、收件人）与总结模型（OpenAI 兼容端点）。
 *               接口均需管理员登录（不加 IgnoreAuth）。
 * @Version: 1.0
 */
@RestController
@RequestMapping("/mail/config")
@Slf4j
public class NotifyConfigController {

    @Resource
    private NotifyConfigService notifyConfigService;
    @Resource
    private ConsultSummaryService consultSummaryService;
    @Resource
    private ConsultReportService consultReportService;

    @ApiOperation("获取通知配置")
    @GetMapping
    public Result<NotifyConfig> getConfig() {
        return Result.payload(notifyConfigService.getConfig());
    }

    @ApiOperation("保存通知配置")
    @PostMapping
    public Result<NotifyConfig> saveConfig(@RequestBody NotifyConfig config) {
        return Result.payload(notifyConfigService.saveConfig(config));
    }

    @ApiOperation("获取系统内置默认提示词（邮件总结链路 + 报告链路），供配置页载入后修改")
    @GetMapping("/prompt-defaults")
    public Result<Map<String, String>> promptDefaults() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.putAll(consultSummaryService.defaultPrompts());
        defaults.putAll(consultReportService.defaultPrompts());
        return Result.payload(defaults);
    }

    @ApiOperation("发送测试邮件")
    @PostMapping("/test")
    public Result<String> sendTestMail(@RequestParam(required = false) String toEmail) {
        try {
            notifyConfigService.sendTestMail(StringUtils.trimToNull(toEmail));
            return Result.success("测试邮件发送成功");
        } catch (Exception e) {
            log.error("测试邮件发送失败: toEmail={}", toEmail, e);
            return Result.fail("测试邮件发送失败：" + e.getMessage());
        }
    }

}
