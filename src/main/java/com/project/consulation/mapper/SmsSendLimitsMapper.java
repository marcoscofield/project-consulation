package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.SmsSendLimits;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 08:53
 * @Description:
 * @Version: 1.0
 */
@Mapper
public interface SmsSendLimitsMapper extends BaseMapper<SmsSendLimits> {

    public void insertSmsSendLimits(@Param("phone_number") String phone_number,
                                   @Param("send_at") String send_at);



}
