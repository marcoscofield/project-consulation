package com.project.consulation.service.impl;

import com.project.consulation.common.Result;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.dto.UserDto;
import com.project.consulation.domain.entity.User;
import com.project.consulation.mapper.UserMapper;
import com.project.consulation.mapper.UserSequenceGeneratorMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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

    @Mock
    private UserSequenceGeneratorMapper userSequenceGeneratorMapper;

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

    @Test
    void registerGeneratesDatePrefixUserCodeWithSixDigitDailySequence() {
        UserServiceImpl service = new UserServiceImpl();
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "jwtTokenService", jwtTokenService);
        ReflectionTestUtils.setField(service, "userSequenceGeneratorMapper", userSequenceGeneratorMapper);
        ReflectionTestUtils.setField(service, "defaultExpireMillis", 3600000L);

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        when(userMapper.selectOne(any())).thenReturn(null);
        when(userSequenceGeneratorMapper.getSeqValue(today)).thenReturn(1);
        when(userMapper.insert(any(User.class))).thenReturn(1);
        when(jwtTokenService.generateToken(eq("13800000000"), any())).thenReturn("token-value");

        UserDto userDto = new UserDto();
        userDto.setUserName("张三");
        userDto.setCompanyName("北京滴普科技股份有限公司");
        userDto.setPhone("13800000000");
        userDto.setEmail("zhangsan@example.com");
        userDto.setPosition("项目经理");
        userDto.setOpenId("wx-openid");

        Result<Map<String, Object>> result = service.register(userDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertEquals("U" + today + "000001", saved.getUserCode());
        verify(userSequenceGeneratorMapper).initSeqIfNotExists(today);
        verify(userSequenceGeneratorMapper).incrementSeqValue(today);
        verify(userSequenceGeneratorMapper).getSeqValue(today);
        assertEquals("Bearer token-value", result.getData().get("token"));
    }
}
