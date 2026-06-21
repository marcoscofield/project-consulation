package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:20
 * @Description: user
 * @Version: 1.0
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    //获取公司数量
    Integer getCompanyCount();

    //获取公司分页列表
    List<CompanyVo> pageList(@Param("pageNo") Integer pageNo, @Param("pageSize") Integer pageSize);
}
