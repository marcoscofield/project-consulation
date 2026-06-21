package com.project.consulation.service;


import com.project.consulation.common.Result;
import com.project.consulation.domain.dto.EmailDto;
import com.project.consulation.domain.vo.VerifyCompanyVo;

import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 18:22
 * @Description: 验证Service
 * @Version: 1.0
 */
public interface VerifyService {

    /**
     * 获取待验证的公司列表
     *
     * @return
     */
    List<VerifyCompanyVo> getVerifyCompanyList(String companyName);


    /**
     * 检查手机号发送短信的频率
     *
     * @param phoneNumber
     * @return
     */
    public boolean checkSmsSendLimit(String phoneNumber);

    /**
     * 插入手机短信验证码
     *
     * @param phoneNumber
     * @param code
     * @param currentTime
     * @param expiredAt
     */
    public void insertSmsVerificationCode(String phoneNumber, String code,
                                       String currentTime, String expiredAt);

    /**
     * 获取手机短信验证码
     *
     * @param phoneNumber
     * @return
     */
    public  Map<String, String> getSmsVerificationCode(String phoneNumber);

    /**
     * 删除手机短信验证码
     *
     * @param phoneNumber
     */
    public void deleteSmsVerificationCode(String phoneNumber);

    /**
     * 检查邮箱发送邮件的频率
     *
     * @param email
     * @return
     */
    boolean checkEmailSendLimit(String email);

    /**
     * 发送邮件验证码
     *
     * @param toEmail
     * @param code
     * @return
     */
    public boolean sendEmailVerification(String toEmail, String code);

    /*
     * @Description: 插入邮箱验证码
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 13:55
     */

    public void insertEmailVerificationCode(String email, String code,
                                            String currentTime, String expiredAt);

    /*
     * @Description: 获取邮箱验证码
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 13:55
     */
    public Map<String, Object> getEmailVerificationCode(String email);

    /*
     * @Description: 删除邮箱验证码
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 13:55
     */
    public void deleteEmailVerificationCode(String email);


    /**
     * 发送邮件
     *
     * @param toEmail
     * @param subject
     * @param content
     * @return
     */
    public Result<String> sendEmail(EmailDto dto);

}
