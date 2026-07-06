package com.project.consulation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.domain.dto.DifyReportSaveRequest;
import com.project.consulation.domain.entity.DifyReport;

/**
 * Dify 工作流报告保存服务。
 */
public interface DifyReportService extends IService<DifyReport> {

    /**
     * 保存 Dify 工作流上报的一轮问答报告。
     *
     * @param request Dify HTTP 节点传入的结构化请求
     * @return 已保存的报告快照
     */
    DifyReport saveTurn(DifyReportSaveRequest request);
}
