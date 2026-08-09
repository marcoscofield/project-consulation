package com.project.consulation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.project.consulation.domain.entity.DifyChatSession;
import com.project.consulation.domain.entity.User;
import com.project.consulation.mapper.DifyChatSessionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DifyChatSessionServiceImplTest {

    @Mock
    private DifyChatSessionMapper difyChatSessionMapper;

    @Test
    void createForUserPersistsOpaqueSessionWithUserSnapshot() {
        DifyChatSessionServiceImpl service = new DifyChatSessionServiceImpl(difyChatSessionMapper);
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        when(difyChatSessionMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(difyChatSessionMapper.insert(any(DifyChatSession.class))).thenReturn(1);

        DifyChatSession session = service.createForUser(user);

        ArgumentCaptor<DifyChatSession> captor = ArgumentCaptor.forClass(DifyChatSession.class);
        verify(difyChatSessionMapper).insert(captor.capture());
        DifyChatSession inserted = captor.getValue();

        assertNotNull(session.getChatSessionId());
        assertTrue(session.getChatSessionId().length() >= 32);
        assertEquals(session.getChatSessionId(), inserted.getChatSessionId());
        assertEquals(12, inserted.getUserId());
        assertEquals("U1001", inserted.getUserCode());
        assertEquals("张三", inserted.getUserName());
        assertEquals("13800000000", inserted.getUserPhone());
        assertEquals("zhangsan@example.com", inserted.getUserEmail());
        assertEquals("北京滴普科技股份有限公司", inserted.getCompanyName());
        assertEquals("ACTIVE", inserted.getStatus());
        assertEquals(Integer.valueOf(0), inserted.getDr());
        assertNotNull(inserted.getCreateTime());
    }

    @Test
    void createForUserReusesExistingActiveSessionForSameUser() {
        DifyChatSessionServiceImpl service = new DifyChatSessionServiceImpl(difyChatSessionMapper);
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        DifyChatSession existing = new DifyChatSession();
        existing.setId(4L);
        existing.setChatSessionId("e01438e46f654ac39be8db7dafedbe9a");
        existing.setUserId(12);
        existing.setUserCode("U1001");
        existing.setStatus("ACTIVE");
        existing.setDr(0);
        when(difyChatSessionMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        DifyChatSession session = service.createForUser(user);

        assertEquals(existing, session);
        assertEquals("e01438e46f654ac39be8db7dafedbe9a", session.getChatSessionId());
        verify(difyChatSessionMapper, never()).insert(any(DifyChatSession.class));
    }

    @Test
    void createNewForUserAlwaysPersistsFreshSession() {
        DifyChatSessionServiceImpl service = new DifyChatSessionServiceImpl(difyChatSessionMapper);
        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .build();
        when(difyChatSessionMapper.insert(any(DifyChatSession.class))).thenReturn(1);

        DifyChatSession session = service.createNewForUser(user);

        ArgumentCaptor<DifyChatSession> captor = ArgumentCaptor.forClass(DifyChatSession.class);
        verify(difyChatSessionMapper).insert(captor.capture());
        assertNotNull(session.getChatSessionId());
        assertEquals(session.getChatSessionId(), captor.getValue().getChatSessionId());
        assertEquals("ACTIVE", captor.getValue().getStatus());
    }

    @Test
    void getByChatSessionIdQueriesActiveSessionOnly() {
        DifyChatSessionServiceImpl service = new DifyChatSessionServiceImpl(difyChatSessionMapper);
        DifyChatSession expected = new DifyChatSession();
        expected.setChatSessionId("chat-session-001");
        when(difyChatSessionMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(expected);

        DifyChatSession actual = service.getByChatSessionId("chat-session-001");

        assertEquals(expected, actual);
        verify(difyChatSessionMapper).selectOne(any(LambdaQueryWrapper.class));
    }
}
