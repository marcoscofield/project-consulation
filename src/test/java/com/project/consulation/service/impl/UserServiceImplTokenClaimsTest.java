package com.project.consulation.service.impl;

import com.project.consulation.common.Result;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.entity.User;
import com.project.consulation.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTokenClaimsTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtTokenService jwtTokenService;

    @Test
    void generateTokenIncludesUserCodeClaim() {
        UserServiceImpl service = new UserServiceImpl();
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "jwtTokenService", jwtTokenService);
        ReflectionTestUtils.setField(service, "defaultExpireMillis", 3600000L);

        User user = User.builder()
                .id(12)
                .userCode("U1001")
                .userName("张三")
                .phone("13800000000")
                .email("zhangsan@example.com")
                .companyName("北京滴普科技股份有限公司")
                .position("项目经理")
                .openId("wx-openid")
                .status("正常")
                .build();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(jwtTokenService.generateToken(eq("13800000000"), any())).thenReturn("token-value");

        Result<Map<String, Object>> result = service.generateToken("13800000000");

        ArgumentCaptor<Map<String, Object>> claimsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(jwtTokenService).generateToken(eq("13800000000"), claimsCaptor.capture());
        assertEquals("U1001", claimsCaptor.getValue().get("userCode"));
        assertEquals("Bearer token-value", result.getData().get("token"));
    }
}
