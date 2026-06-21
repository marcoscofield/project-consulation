package com.project.consulation.mapper;



import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.ConsulationDetail;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


@Mapper
public interface ConsulationDetailMapper extends BaseMapper<ConsulationDetail> {


    /*
     * @Description: 获取通过和不通过的数量
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/9/16 20:32
     */

    Integer getIsPassCount(@Param("consulNo") String consulNo,@Param("isPass") String isPass);

    /*
     * @Description: 获取二次回复的数量
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/9/16 20:32
     */
    Integer getIsSecondAnswerCount(@Param("consulNo") String consulNo);




}
