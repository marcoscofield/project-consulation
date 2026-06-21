package com.project.consulation.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.ConsulNoSeq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-26 20:30
 * @Description: ConsulNoSeqMapper
 * @Version: 1.0
 */
@Mapper
public interface ConsulNoSeqMapper extends BaseMapper<ConsulNoSeq> {


    // 初始化或插入新用户序号（如果不存在）
    void initSeqIfNotExists(@Param("userCode") String userCode);

    // 增加序号（原子操作）
    void incrementSeq(@Param("userCode") String userCode);

    // 获取当前序号
    Integer getSeqValue(@Param("userCode") String userCode);

}
