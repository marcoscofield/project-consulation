package com.project.consulation.config;

import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthInterceptorTest {

    @Mock
    private JwtTokenService jwtTokenService;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void preHandleStoresUserCodeFromJwtClaims() throws Exception {
        JwtAuthInterceptor interceptor = new JwtAuthInterceptor(jwtTokenService, new ObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();

        DecodedJWT decodedJWT = mock(DecodedJWT.class);
        Map<String, Claim> claims = userClaims();
        when(jwtTokenService.verifyToken("token-value")).thenReturn(decodedJWT);
        when(decodedJWT.getClaims()).thenReturn(claims);

        boolean allowed = interceptor.preHandle(request, response, new Object());

        User user = UserContext.getUser();
        assertTrue(allowed);
        assertEquals("U1001", user.getUserCode());
        assertEquals("张三", user.getUserName());
        assertEquals("13800000000", user.getPhone());
    }

    private Map<String, Claim> userClaims() {
        Map<String, Claim> claims = new HashMap<>();
        claims.put("id", intClaim(12));
        claims.put("userCode", claim("U1001"));
        claims.put("userName", claim("张三"));
        claims.put("companyName", claim("北京滴普科技股份有限公司"));
        claims.put("phone", claim("13800000000"));
        claims.put("position", claim("项目经理"));
        claims.put("email", claim("zhangsan@example.com"));
        claims.put("openId", claim("wx-openid"));
        claims.put("role", claim("user"));
        return claims;
    }

    private Claim claim(String value) {
        Claim claim = mock(Claim.class);
        when(claim.asString()).thenReturn(value);
        return claim;
    }

    private Claim intClaim(Integer value) {
        Claim claim = mock(Claim.class);
        when(claim.asInt()).thenReturn(value);
        return claim;
    }
}
