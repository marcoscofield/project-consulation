package com.project.consulation.domain.dto;


import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.project.consulation.config.CleanStringDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-17 22:24
 * @Description:
 * @Version: 1.0
 */
@Data
public class EmailDto implements Serializable {

    private List<String> toEmail;

    private String subject;

    @JsonDeserialize(using = CleanStringDeserializer.class)
    private String content;

}
