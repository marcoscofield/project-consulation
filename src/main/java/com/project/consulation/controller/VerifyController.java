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
                return Result.fail("该手机号没有注册，请先注册");
        }


        if (!isValidPhoneNumber(phone)) {
            return Result.fail("手机号格式错误");
        }

        boolean allowed = verifyService.checkSmsSendLimit(phone);
        if (!allowed) {
            return Result.fail("发送太频繁，请稍后再试");
        }

        String code = String.valueOf(new Random().nextInt(900000) + 100000);
        String currentTime = TimeUntil.now();
        String expiredAt = TimeUntil.nowMinusMinutes(-5);
        // 调用实际短信网关
        String result = aliyunSmsService.sendSms(phone, code);
        if (!result.equals("OK")) {
            return Result.fail("验证码发送失败");
        }

        verifyService.insertSmsVerificationCode(phone, code, currentTime, expiredAt);
        log.info("验证码 {} 已发送到手机号 {}", code, phone);
        return Result.success("验证码发送成功");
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
                return Result.success("验证码校验成功");
            }
            Map result = verifyService.getSmsVerificationCode(phoneNumber);
            if (result == null) {
                return Result.fail("未找到该手机号对应的验证码");
            }

            String storedCode = (String) result.get("code");
            String expiredAt = (String) result.get("expired_at");
            String currentTime = TimeUntil.now();

            if (currentTime.compareTo(expiredAt) > 0) {
                verifyService.deleteSmsVerificationCode(phoneNumber);
                return Result.fail("验证码已过期");
            }
            if (code.equals(storedCode)) {
                verifyService.deleteSmsVerificationCode(phoneNumber);
                return Result.success("验证码校验成功");
            } else {
                return Result.fail("验证码错误");
            }
        } catch (Exception e) {
            log.error("验证码校验失败{}: " + e);
        }
        return Result.fail("验证码校验失败");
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
            return Result.fail("邮件格式错误");
        }
        boolean allowed = verifyService.checkEmailSendLimit(email);
        if (!allowed) {
            return Result.fail("发送太频繁，请稍后再试");
        }
        String code = String.valueOf(new Random().nextInt(900000) + 100000);
        String currentTime = TimeUntil.now();
        String expiredAt = TimeUntil.nowMinusMinutes(-5);

        verifyService.insertEmailVerificationCode(email, code, currentTime, expiredAt);
        boolean result = verifyService.sendEmailVerification(email, code);
        if (result) {
            return Result.success("邮件发送成功");
        }
        return Result.fail("邮件发送失败");
    }

    /**
     * 校验邮件验证码
     */
    @PostMapping("/verify-email-code")
    public Result<String> verifyEmailCode(@RequestParam String email, @RequestParam String code) {
        Map<String, Object> result = verifyService.getEmailVerificationCode(email);
        if (result == null) {
            return Result.fail("未找到该邮箱对应的验证码");
        }
        String storedCode = (String) result.get("code");
        String expiredAt = (String) result.get("expired_at");
        String currentTime = TimeUntil.now();

        if (currentTime.compareTo(expiredAt) > 0) {
            verifyService.deleteEmailVerificationCode(email);
            return Result.fail("验证码已过期");
        }
        if (code.equals(storedCode)) {
            verifyService.deleteEmailVerificationCode(email);
            return Result.success("验证码校验成功");
        }
        return Result.fail("验证码错误");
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
