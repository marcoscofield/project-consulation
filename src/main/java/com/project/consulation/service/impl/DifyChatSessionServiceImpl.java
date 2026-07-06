package com.project.consulation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.User;
import com.project.consulation.mapper.DifyChatSessionMapper;
import com.project.consulation.service.DifyChatSessionService;
import com.project.consulation.untils.TimeUntil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Dify iframe 会话与业务用户映射服务实现。
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class DifyChatSessionServiceImpl extends ServiceImpl<DifyChatSessionMapper, DifyChatSession>
        implements DifyChatSessionService {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final DifyChatSessionMapper difyChatSessionMapper;

    public DifyChatSessionServiceImpl(DifyChatSessionMapper difyChatSessionMapper) {
        this.difyChatSessionMapper = difyChatSessionMapper;
    }

    @Override
    public DifyChatSession createForUser(User user) {
        if (user == null) {
            throw new IllegalStateException("当前用户未登录，无法创建 Dify 会话");
        }

        DifyChatSession existing = getActiveSessionForUser(user);
        if (existing != null) {
            return existing;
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

        difyChatSessionMapper.insert(session);
        return session;
    }

    @Override
    public DifyChatSession getByChatSessionId(String chatSessionId) {
        if (StringUtils.isBlank(chatSessionId)) {
            return null;
        }
        return difyChatSessionMapper.selectOne(new LambdaQueryWrapper<DifyChatSession>()
                .eq(DifyChatSession::getChatSessionId, chatSessionId)
                .eq(DifyChatSession::getStatus, STATUS_ACTIVE)
                .eq(DifyChatSession::getDr, 0));
    }

    private DifyChatSession getActiveSessionForUser(User user) {
        LambdaQueryWrapper<DifyChatSession> wrapper = new LambdaQueryWrapper<DifyChatSession>()
                .eq(DifyChatSession::getStatus, STATUS_ACTIVE)
                .eq(DifyChatSession::getDr, 0)
                .orderByDesc(DifyChatSession::getId)
                .last("limit 1");
        if (user.getId() != null) {
            wrapper.eq(DifyChatSession::getUserId, user.getId());
        } else if (StringUtils.isNotBlank(user.getUserCode())) {
            wrapper.eq(DifyChatSession::getUserCode, user.getUserCode());
        } else if (StringUtils.isNotBlank(user.getPhone())) {
            wrapper.eq(DifyChatSession::getUserPhone, user.getPhone());
        } else {
            return null;
        }
        return difyChatSessionMapper.selectOne(wrapper);
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
