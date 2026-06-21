package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.EamilSendLimits;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-27 09:19
 * @Description: EamilSendLimitsMapper
 * @Version: 1.0
 */
@Mapper
public interface EamilSendLimitsMapper extends BaseMapper<EamilSendLimits> {


    //boolean checkEmailSendLimit(@Param("email") String email);
}
