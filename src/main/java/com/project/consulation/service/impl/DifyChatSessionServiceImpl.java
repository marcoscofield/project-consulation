package com.project.consulation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.User;
import com.project.consulation.mapper.DifyChatSessionMapper;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.untils.TimeUntil;
import com.project.consulation.untils.MessageUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Dify iframe 会话与业务用户映射服务实现。
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class DifyChatSessionServiceImpl extends ServiceImpl<DifyChatSessionMapper, DifyChatSession>
        implements DifyChatSessionService {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final DifyChatSessionMapper difyChatSessionMapper;

    public DifyChatSessionServiceImpl(DifyChatSessionMapper difyChatSessionMapper) {
        this.difyChatSessionMapper = difyChatSessionMapper;
    }

    @Override
    public DifyChatSession createForUser(User user) {
        log.info("创建或复用 Dify 会话开始: user={}", user);
        if (user == null) {
            log.warn("创建或复用 Dify 会话失败，用户为空");
            throw new IllegalStateException(MessageUtil.get("dify.notLoggedIn"));
        }

        DifyChatSession existing = getActiveSessionForUser(user);
        if (existing != null) {
            log.info("复用已有 Dify 会话: user={}, session={}", user, existing);
            return existing;
        }

        DifyChatSession session = createNewForUser(user);
        log.info("未找到可复用会话，已新建 Dify 会话: user={}, session={}", user, session);
        return session;
    }

    @Override
    public DifyChatSession createNewForUser(User user) {
        log.info("强制新建 Dify 会话开始: user={}", user);
        if (user == null) {
            log.warn("强制新建 Dify 会话失败，用户为空");
            throw new IllegalStateException(MessageUtil.get("dify.notLoggedIn"));
        }

        DifyChatSession session = new DifyChatSession();
        session.setChatSessionId(UUID.randomUUID().toString().replace("-", ""));
        session.setUserId(user.getId());
        session.setUserCode(limit(user.getUserCode(), 32));
        session.setUserName(limit(user.getUserName(), 64));
        session.setUserPhone(limit(user.getPhone(), 32));
        session.setUserEmail(limit(user.getEmail(), 128));
        session.setCompanyName(limit(user.getCompanyName(), 128));
        session.setStatus(STATUS_ACTIVE);
        session.setCreateTime(TimeUntil.now());
        session.setDr(0);

        int result = difyChatSessionMapper.insert(session);
        log.info("强制新建 Dify 会话完成: insertResult={}, session={}", result, session);
        return session;
    }

    @Override
    public DifyChatSession getByChatSessionId(String chatSessionId) {
        if (StringUtils.isBlank(chatSessionId)) {
            log.warn("查询 Dify 会话失败，chatSessionId 为空");
            return null;
        }
        log.info("按 chatSessionId 查询 Dify 会话开始: chatSessionId={}", chatSessionId);
        DifyChatSession session = difyChatSessionMapper.selectOne(new LambdaQueryWrapper<DifyChatSession>()
                .eq(DifyChatSession::getChatSessionId, chatSessionId)
                .eq(DifyChatSession::getStatus, STATUS_ACTIVE)
                .eq(DifyChatSession::getDr, 0));
        log.info("按 chatSessionId 查询 Dify 会话完成: chatSessionId={}, session={}", chatSessionId, session);
        return session;
    }

    @Override
    public DifyChatSession getActiveSessionForUser(User user) {
        if (user == null) {
            log.warn("查询用户可用 Dify 会话失败，用户为空");
            return null;
        }
        LambdaQueryWrapper<DifyChatSession> wrapper = new LambdaQueryWrapper<DifyChatSession>()
                .eq(DifyChatSession::getStatus, STATUS_ACTIVE)
                .eq(DifyChatSession::getDr, 0)
                .orderByDesc(DifyChatSession::getId)
                .last("limit 1");
        String matchBy;
        if (user.getId() != null) {
            wrapper.eq(DifyChatSession::getUserId, user.getId());
            matchBy = "userId=" + user.getId();
        } else if (StringUtils.isNotBlank(user.getUserCode())) {
            wrapper.eq(DifyChatSession::getUserCode, user.getUserCode());
            matchBy = "userCode=" + user.getUserCode();
        } else if (StringUtils.isNotBlank(user.getPhone())) {
            wrapper.eq(DifyChatSession::getUserPhone, user.getPhone());
            matchBy = "phone=" + user.getPhone();
        } else {
            log.warn("查询用户可用 Dify 会话失败，用户没有可匹配字段: user={}", user);
            return null;
        }
        log.info("查询用户可用 Dify 会话开始: user={}, matchBy={}", user, matchBy);
        DifyChatSession session = difyChatSessionMapper.selectOne(wrapper);
        log.info("查询用户可用 Dify 会话完成: matchBy={}, session={}", matchBy, session);
        return session;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
