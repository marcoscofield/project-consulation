package com.project.consulation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.project.consulation.common.Result;
import com.project.consulation.compent.AliyunSmsService;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.domain.dto.EmailDto;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.VerifyCompanyVo;
import com.project.consulation.service.UserService;
import com.project.consulation.service.VerifyService;
import com.project.consulation.untils.MessageUtil;
import com.project.consulation.untils.TimeUntil;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;


@RestController
@RequestMapping("/verify")
@Slf4j
public class VerifyController {

    @Resource
    private VerifyService verifyService;
    @Resource
    private AliyunSmsService aliyunSmsService;
    @Resource
    private UserService userService;

    @Value("${login.backend}")
    private boolean loginWithoutCode;

    /**
     * 发送短信验证码
     * type : 类型：1-注册   2-登录     登录时候需要校验是否已经注册
     */
    @ApiOperation("发送短信验证码")
    @PostMapping("/send-sms")
    @IgnoreAuth
    public Result<String> sendSms(@RequestParam String phone, @RequestParam Integer type) {
        //先用手机号获取该人员是否存在
        if (type == 2){
            User user = userService.getOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone).eq(User::getStatus, "正常").eq(User::getDr,0));
            if (user == null)
                return Result.fail(MessageUtil.get("verify.phoneNotRegistered"));
        }


        if (!isValidPhoneNumber(phone)) {
            return Result.fail(MessageUtil.get("verify.invalidPhone"));
        }

        boolean allowed = verifyService.checkSmsSendLimit(phone);
        if (!allowed) {
            return Result.fail(MessageUtil.get("verify.tooFrequent"));
        }

        String code = String.valueOf(new Random().nextInt(900000) + 100000);
        String currentTime = TimeUntil.now();
        String expiredAt = TimeUntil.nowMinusMinutes(-5);
        // 调用实际短信网关
        String result = aliyunSmsService.sendSms(phone, code);
        if (!result.equals("OK")) {
            return Result.fail(MessageUtil.get("verify.codeSendFailed"));
        }

        verifyService.insertSmsVerificationCode(phone, code, currentTime, expiredAt);
        log.info("验证码 {} 已发送到手机号 {}", code, phone);
        return Result.success(MessageUtil.get("verify.codeSendSuccess"));
    }

    /**
     * 校验短信验证码
     */
    @GetMapping("/verify-sms-code")
    @IgnoreAuth
    public Result<String> verifyVerificationCode(@RequestParam String phoneNumber, @RequestParam String code) {
        try {
            //增加一个后门，就是默认所有手机号的验证码输入为88888888，则直接登录
            if (loginWithoutCode && "88888888".equals(code)) {
                return Result.success(MessageUtil.get("verify.codeVerifySuccess"));
            }
            Map result = verifyService.getSmsVerificationCode(phoneNumber);
            if (result == null) {
                return Result.fail(MessageUtil.get("verify.codeNotFoundPhone"));
            }

            String storedCode = (String) result.get("code");
            String expiredAt = (String) result.get("expired_at");
            String currentTime = TimeUntil.now();

            if (currentTime.compareTo(expiredAt) > 0) {
                verifyService.deleteSmsVerificationCode(phoneNumber);
                return Result.fail(MessageUtil.get("verify.codeExpired"));
            }
            if (code.equals(storedCode)) {
                verifyService.deleteSmsVerificationCode(phoneNumber);
                return Result.success(MessageUtil.get("verify.codeVerifySuccess"));
            } else {
                return Result.fail(MessageUtil.get("verify.codeWrong"));
            }
        } catch (Exception e) {
            log.error("验证码校验失败{}: " + e);
        }
        return Result.fail(MessageUtil.get("verify.codeVerifyFailed"));
    }

    public boolean validPhoneCode(String phoneNumber) {
        String regex = "^1[3-9]\\d{8}$";
        return Pattern.matches(regex, phoneNumber);
    }

    /**
     * 发送邮件验证码
     */
    @PostMapping("/send-email-verification")
    public Result<String> sendEmailVerification(@RequestParam String email) {
        if (!isValidEmail(email)) {
            return Result.fail(MessageUtil.get("verify.invalidEmail"));
        }
        boolean allowed = verifyService.checkEmailSendLimit(email);
        if (!allowed) {
            return Result.fail(MessageUtil.get("verify.tooFrequent"));
        }
        String code = String.valueOf(new Random().nextInt(900000) + 100000);
        String currentTime = TimeUntil.now();
        String expiredAt = TimeUntil.nowMinusMinutes(-5);

        verifyService.insertEmailVerificationCode(email, code, currentTime, expiredAt);
        boolean result = verifyService.sendEmailVerification(email, code);
        if (result) {
            return Result.success(MessageUtil.get("verify.emailSendSuccess"));
        }
        return Result.fail(MessageUtil.get("verify.emailSendFailed"));
    }

    /**
     * 校验邮件验证码
     */
    @PostMapping("/verify-email-code")
    public Result<String> verifyEmailCode(@RequestParam String email, @RequestParam String code) {
        Map<String, Object> result = verifyService.getEmailVerificationCode(email);
        if (result == null) {
            return Result.fail(MessageUtil.get("verify.codeNotFoundEmail"));
        }
        String storedCode = (String) result.get("code");
        String expiredAt = (String) result.get("expired_at");
        String currentTime = TimeUntil.now();

        if (currentTime.compareTo(expiredAt) > 0) {
            verifyService.deleteEmailVerificationCode(email);
            return Result.fail(MessageUtil.get("verify.codeExpired"));
        }
        if (code.equals(storedCode)) {
            verifyService.deleteEmailVerificationCode(email);
            return Result.success(MessageUtil.get("verify.codeVerifySuccess"));
        }
        return Result.fail(MessageUtil.get("verify.codeWrong"));
    }


    @ApiOperation("检查公司名称")
    @GetMapping("/check-company-name")
    @IgnoreAuth
    public Result<List<VerifyCompanyVo>> checkCompanyName(@RequestParam String companyName) {
        List<VerifyCompanyVo> companyList = verifyService.getVerifyCompanyList(companyName);
        return Result.payload(companyList);
    }

    @ApiOperation("发送邮件")
    @PostMapping("/send-email")
    @IgnoreAuth
    public Result<String> sendEmail(@RequestBody EmailDto dto) {
        return verifyService.sendEmail(dto);
    }


    /**
     * 工具方法
     */
    private boolean isValidPhoneNumber(String phoneNumber) {
        return Pattern.matches("^1[3-9]\\d{9}$", phoneNumber);
    }

    private boolean isValidEmail(String email) {
        return Pattern.matches("^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-.]+$", email);
    }

}
