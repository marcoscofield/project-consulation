package com.project.consulation.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.project.consulation.common.Result;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.config.UserContext;
import com.project.consulation.domain.dto.DifyReportSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.DifyReport;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.service.DifyReportService;
import com.project.consulation.untils.TimeUntil;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:03
 * @Description: 咨询管理
 * @Version: 1.0
 */
@RestController
public class ConsulationController {

    @Resource
    private ConsulationService consulationService;

    @Resource
    private DifyReportService difyReportService;

    @Resource
    private DifyChatSessionService difyChatSessionService;

    //--------------------------------------------B端接口-------------------------------------------------------
    @ApiOperation("获取咨询列表中的公司")
    @GetMapping("/consul/list")
    public Result<Page<CompanyVo>> getConsulCompanyList(@RequestParam(defaultValue = "1") Integer pageNo,
                                                       @RequestParam (defaultValue = "10") Integer pageSize){
        return Result.payload(consulationService.getConsulCompanyList(pageNo, pageSize));
    }

    @ApiOperation("根据公司名称查询咨询记录")
    @GetMapping("/consul/company/list")
    public Result<Page<Consulation>> getConsulByCompany(@RequestParam String companyName,
                                                        @RequestParam(defaultValue = "1") Integer pageNo,
                                                        @RequestParam(defaultValue = "10") Integer pageSize,
                                                       String keyword){
        return Result.payload(consulationService.getConsulByCompany(companyName, pageNo, pageSize,keyword));
    }


    @ApiOperation("获取咨询详情")
    @GetMapping("/consul/detail")
    @IgnoreAuth
    public Result<Map<String, Object>> getConsulDetail(@RequestParam String consulNo){
        return Result.payload(consulationService.getConsulDetail(consulNo));
    }




    //--------------------------------------------工作流程接口-------------------------------------------------------
    @ApiOperation("新增咨询记录")
    @PostMapping("/consul/add")
    @IgnoreAuth
    public String saveConsul(@RequestBody Consulation consulation){
        return consulationService.insertConsul(consulation);
    }

    @ApiOperation("修改咨询记录状态")
    @PutMapping("/consul/update")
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
    @PostMapping("/consul/add/detail")
    @IgnoreAuth
    public int insertConsulDetail(@RequestBody ConsulationDetail consulationDetail){
        return consulationService.insertConsulDetail(consulationDetail);
    }

    @ApiOperation("保存 Dify 每轮问答报告")
    @PostMapping({"/dify/report/save-turn", "/dify/report/save-lead-turn"})
    @IgnoreAuth
    public Result<DifyReport> saveDifyReportTurn(@RequestBody DifyReportSaveRequest request) {
        return Result.payload(difyReportService.saveTurn(request));
    }

    @ApiOperation("创建 Dify iframe 聊天会话")
    @PostMapping("/dify/session")
    public Result<Map<String, String>> createDifySession() {
        User user = UserContext.getUser();
        if (user == null) {
            return Result.fail(401, "请先登录");
        }
        DifyChatSession session = difyChatSessionService.createForUser(user);
        Map<String, String> data = new HashMap<>();
        data.put("chatSessionId", session.getChatSessionId());
        return Result.payload(data);
    }

    @ApiOperation("新增可靠度分析")
    @PostMapping("/consul/add/reliable")
    @IgnoreAuth
    public boolean insertReliable(@RequestParam String consulNo,@RequestParam String  detail){
        ReliabilityAnalysis reliabilityAnalysis = ReliabilityAnalysis.builder().consulNo(consulNo).detail(detail).build();
        return consulationService.insertReliable(reliabilityAnalysis);
    }


    @ApiOperation("获取咨询记录的答案")
    @GetMapping("/consul/coze/answers")
    @IgnoreAuth
    public List<Map<String, Object>> getConsulAnswers(@RequestParam String consulNo){
        return consulationService.getConsulAnswers(consulNo);
    }



}
