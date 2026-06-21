package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.vo.CompanyVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:32
 * @Description: ConsulationMapper
 * @Version: 1.0
 */
@Mapper
public interface ConsulationMapper extends BaseMapper<Consulation> {

    Integer getConsulCompanyCount();

    List<CompanyVo> getConsulCompanyList(@Param("pageNo") Integer pageNo, @Param("pageSize") Integer pageSize);

    Integer getConsulCountByCompany(@Param("companyName") String companyName,@Param("keyword") String keyword);

    List<Consulation> getConsulByCompany(@Param("companyName") String companyName, @Param("pageNo") Integer pageNo, @Param("pageSize") Integer pageSize,@Param("keyword") String keyword);

}
