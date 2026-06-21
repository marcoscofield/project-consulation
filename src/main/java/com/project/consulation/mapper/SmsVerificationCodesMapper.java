package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.SmsVerificationCodes;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-26 22:14
 * @Description:
 * @Version: 1.0
 */
@Mapper
public interface SmsVerificationCodesMapper extends BaseMapper<SmsVerificationCodes> {


    void deleteExperied(@Param("phoneNumber") String phoneNumber, @Param("oneMinuteAgo") String oneMinuteAgo);

    Integer getCount(@Param("phoneNumber") String phoneNumber);

     Integer insertSmsValues(@Param("phone_number") String phone_number,
                                @Param("code") String code,
                                @Param("created_at") String created_at,
                                @Param("expired_at") String expired_at);

}
