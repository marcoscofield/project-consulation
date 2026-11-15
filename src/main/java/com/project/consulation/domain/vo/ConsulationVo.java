package com.project.consulation.domain.vo;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.project.consulation.enums.ConsulStatusEnum;
import lombok.Data;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 13:28
 * @Description: 咨询情况的实体表
 * @Version: 1.0
 */
@Data
public class ConsulationVo {



    private String companyName;

    private String userName;

    //项目名称
    private String projectName;

    //项目地点
    private String projectLocation;

    private String userPhone;

    private String userEmail;

    private String consulTime;

    private String consulType;

    //花费的总时长
    private String costTime;

    private String consulStatus;

    // 通过
    private String pass;

    //多次澄清
    private String multi;

    //未通过
    private String fail;

    //咨询完成后的整体总结
    private String summary;

}
