package com.project.consulation.service.impl;


import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.domain.entity.Consulation;
import com.project.consulation.domain.entity.ConsulationDetail;
import com.project.consulation.domain.entity.ReliabilityAnalysis;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.domain.vo.ConsulationVo;
import com.project.consulation.mapper.ConsulNoSeqMapper;
import com.project.consulation.mapper.ConsulationDetailMapper;
import com.project.consulation.mapper.ConsulationMapper;
import com.project.consulation.mapper.ReliabilityAnalysisMapper;
import com.project.consulation.service.ConsulationService;
import com.project.consulation.untils.TimeUntil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.beanutils.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:31
 * @Description: Consulation
 * @Version: 1.0
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class ConsulationServiceImpl extends ServiceImpl<ConsulationMapper, Consulation> implements ConsulationService {

    @Resource
    private ConsulationMapper consulationMapper;
    @Resource
    private ConsulNoSeqMapper consulNoSeqMapper;
    @Resource
    private ConsulationDetailMapper consulationDetailMapper;
    @Resource
    private ReliabilityAnalysisMapper reliabilityAnalysisMapper;

    @Override
    public Page<CompanyVo> getConsulCompanyList(Integer pageNo, Integer pageSize) {
        Page<CompanyVo> page = new Page<>();
        //查询总数
        page.setTotal(consulationMapper.getConsulCompanyCount());
        //分页信息
        page.setRecords(consulationMapper.getConsulCompanyList(pageNo - 1, pageSize));
        return page;
    }

    @Override
    public Page<Consulation> getConsulByCompany(String companyName, Integer pageNo, Integer pageSize, String keyword) {
        Page<Consulation> page = new Page<>();
        page.setTotal(consulationMapper.getConsulCountByCompany(companyName, keyword));
        page.setRecords(consulationMapper.getConsulByCompany(companyName, (pageNo - 1) * pageSize, pageSize, keyword));
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String insertConsul(Consulation consulation) {
        consulation.setConsulNo(generateConsulNo(consulation.getUserCode()));
        consulation.setConsulTime(TimeUntil.now());
        int result = consulationMapper.insert(consulation);
        return consulation.getConsulNo();
    }

    @Override
    public int insertConsulDetail(ConsulationDetail consulationDetail) {
        return consulationDetailMapper.insert(consulationDetail);
    }

    @Override
    public Map<String, Object> getConsulDetail(String consulNo) {
        try {
            Consulation consulation = consulationMapper.selectOne(new LambdaQueryWrapper<Consulation>().eq(Consulation::getConsulNo, consulNo));
            if (consulation != null) {
                Map<String, Object> hashMap = new HashMap<>();
                ConsulationVo consulationVo = new ConsulationVo();
                BeanUtils.copyProperties(consulationVo, consulation);
                //获取通过的咨询数量
                Integer pass = consulationDetailMapper.getIsPassCount(consulNo, "通过");
                //获取未通过的咨询数量
                Integer fail = consulationDetailMapper.getIsPassCount(consulNo, "不通过");
                //获取多次澄清的咨询数量
                Integer multi = consulationDetailMapper.getIsSecondAnswerCount(consulNo);
                consulationVo.setPass(pass + "个");
                consulationVo.setFail(fail + "个");
                consulationVo.setMulti(multi + "个");
                hashMap.put("basicInfo", consulationVo);

                ReliabilityAnalysis reliabilityAnalysis = reliabilityAnalysisMapper.selectOne(new LambdaQueryWrapper<ReliabilityAnalysis>().eq(ReliabilityAnalysis::getConsulNo, consulNo));
                if (reliabilityAnalysis != null) {
                    if (reliabilityAnalysis.getDetail().contains("`json")) {
                        String cleanedJson = reliabilityAnalysis.getDetail()
                                .trim()
                                .replaceAll("^(?:```(?:json)?\\s*)", "")
                                .replaceAll("\\s*```$", "");
                        JSONObject object = JSONObject.parseObject(cleanedJson);
                        hashMap.put("reliableInfo", object);
                    } else {
                        hashMap.put("reliableInfo", reliabilityAnalysis.getDetail());
                    }
                }
                List<ConsulationDetail> consulationDetails = consulationDetailMapper.selectList(new LambdaQueryWrapper<ConsulationDetail>().eq(ConsulationDetail::getConsulNo, consulNo));
                List<Map<String, Object>> list = new ArrayList<>();
                Map<String, List<ConsulationDetail>> grouped = consulationDetails.stream()
                        .sorted(Comparator.comparing(ConsulationDetail::getId)) // 全局
                        .collect(Collectors.groupingBy(
                                ConsulationDetail::getQuestion,
                                TreeMap::new,
                                Collectors.collectingAndThen(
                                        Collectors.toList(),
                                        list1 -> {
                                            list1.sort(Comparator.comparing(ConsulationDetail::getId));
                                            return list1;
                                        }
                                )
                        ));
                grouped.forEach((k, v) -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("question", k);
                    map.put("answer", v);

                    ConsulationDetail consulationDetail = v.stream().max(Comparator.comparing(ConsulationDetail::getId)).get();

                    map.put("isPass", consulationDetail.getIsPass());
                    map.put("isSecondAnswer", consulationDetail.getIsSecondAnswer());
                    list.add(map);

                });
                hashMap.put("detailInfo", list);

                return hashMap;
            }
        } catch (Exception e) {
            log.error("获取咨询详情失败:{}", e);
        }
        return Collections.emptyMap();
    }

    @Override
    public boolean insertReliable(ReliabilityAnalysis reliabilityAnalysis) {
        reliabilityAnalysisMapper.insert(reliabilityAnalysis);
        return true;
    }

    @Override
    public List<Map<String, Object>> getConsulAnswers(String consulNo) {
        List<Map<String, Object>> list = new ArrayList<>();
        List<ConsulationDetail> consulationDetails = consulationDetailMapper.selectList(new LambdaQueryWrapper<ConsulationDetail>().eq(ConsulationDetail::getConsulNo, consulNo).eq(ConsulationDetail::getDr, 0));

        Map<String, List<ConsulationDetail>> listMap = consulationDetails.stream()
                .collect(Collectors.groupingBy(
                        ConsulationDetail::getQuestion,
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list1 -> {
                                    list1.sort(Comparator.comparing(ConsulationDetail::getId));
                                    return list1;
                                }
                        )
                ))
                .entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getValue().get(0).getId()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));


        // 获取所有键值对的条目集合
        List<Map.Entry<String, List<ConsulationDetail>>> entries = new ArrayList<>(listMap.entrySet());


        for (int i = 1; i <= entries.size(); i++) {
            Map.Entry<String, List<ConsulationDetail>> entry = entries.get(i - 1);
            String k = entry.getKey();
            List<ConsulationDetail> v = entry.getValue();

            Map<String, Object> map = new HashMap<>();
            map.put("问题" + i, k);

            for (int j = 1; j <= v.size(); j++) {
                map.put("回答" + j, v.get(j - 1).getAnswer());
                map.put("判定依据" + j, v.get(j - 1).getAdvice());

            }
            list.add(map);
        }


        return list;
    }


    public String generateConsulNo(String userCode) {
        // 1. 确保该用户的序号记录存在（首次咨询时初始化）
        consulNoSeqMapper.initSeqIfNotExists(userCode);

        // 2. 递增序号
        consulNoSeqMapper.incrementSeq(userCode);

        // 3. 获取最新序号
        Integer seq = consulNoSeqMapper.getSeqValue(userCode);
        if (seq == null) {
            throw new RuntimeException("Failed to generate consultation number for user: " + userCode);
        }

        // 4. 格式化：用户编号（前5位）+ 3位序号（001起）
        String userCode5 = String.format("%-5s", userCode).substring(0, 5); // 确保至少5位？见下方说明
        return String.format("%s%03d", userCode5, seq);
    }

}
