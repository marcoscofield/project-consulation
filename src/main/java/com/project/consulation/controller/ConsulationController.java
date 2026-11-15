package com.project.consulation.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.project.consulation.common.Result;
import com.project.consulation.config.IgnoreAuth;
import com.project.consulation.config.UserContext;
import com.project.consulation.untils.MessageUtil;
import com.project.consulation.domain.dto.ConsulationDetailSaveRequest;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.enums.ConsulStatusEnum;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.untils.TimeUntil;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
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
@Slf4j
public class ConsulationController {

    @Resource
    private ConsulationService consulationService;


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
        log.info("新增咨询记录请求: consulation={}", consulation);
        String consulNo = consulationService.insertConsul(consulation);
        log.info("新增咨询记录完成: consulNo={}, consulation={}", consulNo, consulation);
        return consulNo;
    }

    @ApiOperation("修改咨询记录状态")
    @PutMapping("/consul/update")
    @IgnoreAuth
    public boolean updateConsulStatus(@RequestParam String consulNo,
                                      @RequestParam Integer consulStatus){
        log.info("修改咨询记录状态请求: consulNo={}, consulStatus={}", consulNo, consulStatus);
        Consulation consulation = consulationService.getOne(new LambdaQueryWrapper<Consulation>().eq(Consulation::getConsulNo, consulNo));
        if (consulation == null) {
            log.warn("修改咨询记录状态失败，未找到咨询记录: consulNo={}, consulStatus={}", consulNo, consulStatus);
            return false;
        }
        String costTime = TimeUntil.calculateTimeDifference(consulation.getConsulTime(),TimeUntil.now());
        consulation.setConsulStatus(ConsulStatusEnum.getEnumByType(consulStatus));
        consulation.setCostTime(costTime);
        consulationService.saveOrUpdate(consulation);
        log.info("修改咨询记录状态完成: consulNo={}, consulStatus={}, costTime={}, consulation={}",
                consulNo, consulation.getConsulStatus(), costTime, consulation);
        return true;
    }

    @ApiOperation("新增咨询记录详情")
    @PostMapping({"/consul/add/detail", "/dify/report/save-lead-turn"})
    @IgnoreAuth
    public int insertConsulDetail(@RequestBody ConsulationDetailSaveRequest request){
        log.info("新增咨询明细请求: request={}", request);
        int result = consulationService.insertConsulDetail(request);
        log.info("新增咨询明细完成: result={}, request={}", result, request);
        return result;
    }



    @ApiOperation("创建 Dify iframe 聊天会话")
    @PostMapping("/dify/session")
    public Result<Map<String, String>> createDifySession(@RequestBody(required = false) Consulation payload) {
        return resolveDifySession(false, payload);
    }

    @ApiOperation("强制创建新的 Dify iframe 聊天会话")
    @PostMapping("/dify/session/new")
    public Result<Map<String, String>> createNewDifySession(@RequestBody(required = false) Consulation payload) {
        return resolveDifySession(true, payload);
    }

    private Result<Map<String, String>> resolveDifySession(boolean forceNew, Consulation payload) {
        User user = UserContext.getUser();
        log.info("Dify 会话解析开始: forceNew={}, user={}", forceNew, user);
        if (user == null) {
            log.warn("Dify 会话解析失败，用户未登录: forceNew={}", forceNew);
            return Result.fail(401, MessageUtil.get("consul.loginRequired"));
        }

        Consulation latest = getLatestConsulationForUser(user);
        boolean resumable = latest != null && !isConsulationFinished(latest) && !forceNew;
        log.info("Dify 会话解析分支: forceNew={}, resumable={}, latest={}", forceNew, resumable, latest);
        if (forceNew && latest != null && !isConsulationFinished(latest)) {
            closeLatestRunningConsulation(latest);
        }

        DifyChatSession session = resumable
                ? difyChatSessionService.getActiveSessionForUser(user)
                : difyChatSessionService.createNewForUser(user);
        if (session == null) {
            log.warn("Dify 会话解析未获取到可用 session，准备兜底新建: forceNew={}, resumable={}, user={}, latest={}",
                    forceNew, resumable, user, latest);
            session = difyChatSessionService.createNewForUser(user);
        }

        // 前端按界面语言传入的开场白，存到会话映射；创建咨询主记录时落库，报告首轮 AI 提问使用
        if (payload != null && StringUtils.isNotBlank(payload.getOpeningMessage())
                && !payload.getOpeningMessage().equals(session.getOpeningStatement())) {
            session.setOpeningStatement(payload.getOpeningMessage());
            difyChatSessionService.updateById(session);
        }

        Map<String, String> data = new HashMap<>();
        data.put("mode", resumable ? "RESUME" : "NEW");
        data.put("chatSessionId", session.getChatSessionId());
        data.put("difyUserId", buildDifyUserId(user, session));
        if (resumable) {
            putIfNotBlank(data, "conversationId", latest.getConversationId());
            putIfNotBlank(data, "consulNo", latest.getConsulNo());
            putIfNotBlank(data, "currentQ", latest.getCurrentQ());
            putIfNotBlank(data, "consulStatus", latest.getConsulStatus());
        }
        log.info("Dify 会话解析完成: forceNew={}, mode={}, session={}, responseData={}",
                forceNew, data.get("mode"), session, data);
        return Result.payload(data);
    }

    private Consulation getLatestConsulationForUser(User user) {
        LambdaQueryWrapper<Consulation> wrapper = new LambdaQueryWrapper<Consulation>()
                .eq(Consulation::getDr, 0)
                .orderByDesc(Consulation::getId)
                .last("limit 1");
        String matchBy;
        if (StringUtils.isNotBlank(user.getUserCode())) {
            wrapper.eq(Consulation::getUserCode, user.getUserCode());
            matchBy = "userCode=" + user.getUserCode();
        } else if (StringUtils.isNotBlank(user.getPhone())) {
            wrapper.eq(Consulation::getUserPhone, user.getPhone());
            matchBy = "phone=" + user.getPhone();
        } else if (StringUtils.isNotBlank(user.getEmail())) {
            wrapper.eq(Consulation::getUserEmail, user.getEmail());
            matchBy = "email=" + user.getEmail();
        } else {
            log.warn("查询最近咨询失败，用户没有可匹配字段: user={}", user);
            return null;
        }
        log.info("查询最近咨询开始: user={}, matchBy={}", user, matchBy);
        Consulation latest = consulationService.getOne(wrapper, false);
        log.info("查询最近咨询完成: matchBy={}, latest={}", matchBy, latest);
        return latest;
    }

    private boolean isConsulationFinished(Consulation consulation) {
        if (consulation == null) {
            return false;
        }
        if ("done".equalsIgnoreCase(StringUtils.trimToEmpty(consulation.getCurrentQ()))) {
            return true;
        }
        String status = consulation.getConsulStatus();
        return StringUtils.isNotBlank(status) && !ConsulStatusEnum.RUNNING.getValue().equals(status);
    }

    private void closeLatestRunningConsulation(Consulation consulation) {
        log.info("强制新对话，关闭上一轮未完成咨询开始: consulation={}", consulation);
        consulation.setConsulStatus(ConsulStatusEnum.GIVE_UP.getValue());
        if (StringUtils.isNotBlank(consulation.getConsulTime())) {
            consulation.setCostTime(TimeUntil.calculateTimeDifference(consulation.getConsulTime(), TimeUntil.now()));
        }
        consulationService.saveOrUpdate(consulation);
        log.info("强制新对话，关闭上一轮未完成咨询完成: consulation={}", consulation);
    }

    private String buildDifyUserId(User user, DifyChatSession session) {
        String userCode = firstNonBlank(
                user.getUserCode(),
                user.getId() == null ? null : String.valueOf(user.getId()),
                user.getPhone(),
                session.getChatSessionId());
        return userCode + "_" + session.getChatSessionId();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return "";
    }

    private void putIfNotBlank(Map<String, String> data, String key, String value) {
        if (StringUtils.isNotBlank(value)) {
            data.put(key, value);
        }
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
