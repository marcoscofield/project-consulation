package com.project.consulation.domain.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-09-23 17:20
 * @Description:
 * @Version: 1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChatModel implements Serializable {

    private String model;

    private List<Map<String,String>> tools;

    private String input;

}
