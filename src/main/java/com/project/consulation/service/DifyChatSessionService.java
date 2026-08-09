package com.project.consulation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.User;

/**
 * Dify iframe 会话与业务用户映射服务。
 */
public interface DifyChatSessionService extends IService<DifyChatSession> {

    /**
     * 为当前登录用户创建一个可透传给 Dify 的不透明会话 ID。
     *
     * @param user 当前登录用户
     * @return 已保存的会话映射
     */
    DifyChatSession createForUser(User user);

    /**
     * 为当前登录用户强制创建一个新的 Dify 业务会话 ID。
     *
     * @param user 当前登录用户
     * @return 已保存的新会话映射
     */
    DifyChatSession createNewForUser(User user);

    /**
     * 查询当前登录用户最近一个有效 Dify 业务会话。
     *
     * @param user 当前登录用户
     * @return 最近一个有效会话，找不到时返回 null
     */
    DifyChatSession getActiveSessionForUser(User user);

    /**
     * 根据透传给 Dify 的会话 ID 查询有效映射。
     *
     * @param chatSessionId 不透明会话 ID
     * @return 会话映射，找不到时返回 null
     */
    DifyChatSession getByChatSessionId(String chatSessionId);
}
