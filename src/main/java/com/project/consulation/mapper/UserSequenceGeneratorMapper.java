package com.project.consulation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserSequenceGeneratorMapper {

    /**
     * 初始化序列（如果不存在）
     * @param seqName
     */
    void initSeqIfNotExists(@Param("seqName") String seqName);

    /**
     * 自增序列
     * @param seqName
     */
    void incrementSeqValue(@Param("seqName") String seqName);
    /**
     * 获取序列值
     * @param seqName
     * @return
     */
    Integer getSeqValue(@Param("seqName") String seqName);
}
