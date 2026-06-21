package com.project.consulation.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.project.consulation.common.Result;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.untils.TimeUntil;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:03
 * @Description: 咨询管理
 * @Version: 1.0
 */
@RestController
@RequestMapping("consul")
public class ConsulationController {

    @Resource
    private ConsulationService consulationService;

    //--------------------------------------------B端接口-------------------------------------------------------
    @ApiOperation("获取咨询列表中的公司")
    @GetMapping("/list")
    public Result<Page<CompanyVo>> getConsulCompanyList(@RequestParam(defaultValue = "1") Integer pageNo,
                                                       @RequestParam (defaultValue = "10") Integer pageSize){
        return Result.payload(consulationService.getConsulCompanyList(pageNo, pageSize));
    }

    @ApiOperation("根据公司名称查询咨询记录")
    @GetMapping("/company/list")
    public Result<Page<Consulation>> getConsulByCompany(@RequestParam String companyName,
                                                        @RequestParam(defaultValue = "1") Integer pageNo,
                                                        @RequestParam(defaultValue = "10") Integer pageSize,
                                                       String keyword){
        return Result.payload(consulationService.getConsulByCompany(companyName, pageNo, pageSize,keyword));
    }


    @ApiOperation("获取咨询详情")
    @GetMapping("/detail")
    @IgnoreAuth
    public Result<Map<String, Object>> getConsulDetail(@RequestParam String consulNo){
        return Result.payload(consulationService.getConsulDetail(consulNo));
    }




    //--------------------------------------------Coze接口-------------------------------------------------------
    @ApiOperation("新增咨询记录")
    @PostMapping("/add")
    @IgnoreAuth
    public String saveConsul(@RequestBody Consulation consulation){
        return consulationService.insertConsul(consulation);
    }

    @ApiOperation("修改咨询记录状态")
    @PutMapping("/update")
    @IgnoreAuth
    public boolean updateConsulStatus(@RequestParam String consulNo,
                                      @RequestParam Integer consulStatus){
        Consulation consulation = consulationService.getOne(new LambdaQueryWrapper<Consulation>().eq(Consulation::getConsulNo, consulNo));
        if (consulation == null)
            return false;
        String costTime = TimeUntil.calculateTimeDifference(consulation.getConsulTime(),TimeUntil.now());
        consulation.setConsulStatus(ConsulStatusEnum.getEnumByType(consulStatus));
        consulation.setCostTime(costTime);
        consulationService.saveOrUpdate(consulation);
        return true;
    }

    @ApiOperation("新增咨询记录详情")
    @PostMapping("/add/detail")
    @IgnoreAuth
    public int insertConsulDetail(@RequestBody ConsulationDetail consulationDetail){
        return consulationService.insertConsulDetail(consulationDetail);
    }

    @ApiOperation("新增可靠度分析")
    @PostMapping("/add/reliable")
    @IgnoreAuth
    public boolean insertReliable(@RequestParam String consulNo,@RequestParam String  detail){
        ReliabilityAnalysis reliabilityAnalysis = ReliabilityAnalysis.builder().consulNo(consulNo).detail(detail).build();
        return consulationService.insertReliable(reliabilityAnalysis);
    }


    @ApiOperation("获取咨询记录的答案")
    @GetMapping("/coze/answers")
    @IgnoreAuth
    public List<Map<String, Object>> getConsulAnswers(@RequestParam String consulNo){
        return consulationService.getConsulAnswers(consulNo);
    }



}
