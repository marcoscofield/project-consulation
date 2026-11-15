package com.project.consulation.controller;

import com.project.consulation.common.Result;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.service.ConsultReportService;
import com.project.consulation.service.ConsultSummaryService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * @Author: ethan
 * @Description: 客户项目交接报告。view 为签名链接免登录只读访问（邮件/附件链接）；
 *               link 与 regenerate 走 console 登录态（JWT 拦截器默认鉴权）。
 * @Version: 1.0
 */
@RestController
@Slf4j
public class ConsultReportController {

    @Resource
    private ConsultReportService consultReportService;
    @Resource
    private ConsultSummaryService consultSummaryService;

    @ApiOperation("报告页查看（签名链接免登录只读）")
    @IgnoreAuth
    @GetMapping(value = "/consul/report/view", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> view(@RequestParam String consulNo,
                                       @RequestParam(defaultValue = "zh") String lang,
                                       @RequestParam(required = false) Long expire,
                                       @RequestParam(required = false) String token) {
        String html = consultReportService.renderView(consulNo, lang, expire, token);
        if (StringUtils.isBlank(html)) {
            String tip = "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\"><title>报告生成中</title></head>"
                    + "<body style=\"font-family:sans-serif;padding:60px;text-align:center\">"
                    + "<h3>报告尚未生成，或正在生成中</h3>"
                    + "<p>对话完成后会自动生成报告与发送邮件，约需 1-2 分钟，请稍后刷新本页。</p>"
                    + "<p>若超过 5 分钟仍无法查看，请在咨询列表点击「重新生成」。</p>"
                    + "<p style=\"color:#999\">The report is being generated (1-2 min after the conversation completes). Please refresh later.</p>"
                    + "</body></html>";
            return ResponseEntity.status(403)
                    .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                    .body(tip);
        }
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(html);
    }

    @ApiOperation("获取报告页签名访问地址（console 登录态）")
    @GetMapping("/consul/report/link")
    public Result<Map<String, String>> link(@RequestParam String consulNo,
                                            @RequestParam(defaultValue = "zh") String lang) {
        Map<String, String> data = new HashMap<>();
        data.put("url", consultReportService.buildSignedUrl(consulNo, lang));
        return Result.payload(data);
    }

    @ApiOperation("手动重新生成交接报告（异步执行，稍后刷新查看）；resendMail=true 时生成成功后重发中英文通知邮件")
    @PostMapping("/consul/report/regenerate")
    public Result<Boolean> regenerate(@RequestParam String consulNo,
                                      @RequestParam(defaultValue = "false") boolean resendMail) {
        if (resendMail) {
            consultReportService.triggerGenerateAsync(consulNo,
                    () -> consultSummaryService.sendReportReadyMails(consulNo));
        } else {
            consultReportService.triggerGenerateAsync(consulNo);
        }
        return Result.payload(Boolean.TRUE);
    }
}
