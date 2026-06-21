package com.project.consulation.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.vo.CompanyVo;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:31
 * @Description: Consulation
 * @Version: 1.0
 */
public interface ConsulationService extends IService<Consulation> {

    /**
     * 获取咨询列表中的公司
     * @param pageNo
     * @param pageSize
     * @return
     */
    public Page<CompanyVo> getConsulCompanyList(Integer pageNo, Integer pageSize);

    /**
     * 根据公司名称查询咨询记录
     * @param companyName
     * @param pageNo
     * @param pageSize
     * @return
     */
    public Page<Consulation> getConsulByCompany(String companyName, Integer pageNo, Integer pageSize,String keyword);

    /**
     * 新增咨询记录
     * @param consulation
     * @return
     */
    public String insertConsul(Consulation consulation);


    /**
     * 新增咨询记录详情
     * @param consulationDetail
     * @return
     */
    public int insertConsulDetail(ConsulationDetail consulationDetail);

    /**
     * 获取咨询详情
     * @param consulNo
     * @return
     */
    public Map<String, Object> getConsulDetail(String consulNo);

    /**
     * 新增可靠度分析
     * @param reliabilityAnalysis
     * @return
     */
    public boolean insertReliable( ReliabilityAnalysis reliabilityAnalysis);


    /**
     * 根据咨询编号获取咨询答案
     * @param consulNo
     * @return
     */
    List<Map<String, Object>> getConsulAnswers(@RequestParam String consulNo);



}
