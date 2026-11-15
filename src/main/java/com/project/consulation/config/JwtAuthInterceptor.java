package com.project.consulation.config;

import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.consulation.common.Result;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.entity.User;
import com.project.consulation.untils.MessageUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.Map;

@Component
@Slf4j
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtTokenService jwtTokenService;

    private final ObjectMapper objectMapper; // <-- 新增

    public JwtAuthInterceptor(JwtTokenService jwtTokenService, ObjectMapper objectMapper) { // <-- 修改构造函数
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
    }


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            Method method = handlerMethod.getMethod();

            // 如果标记了 @IgnoreAuth，直接放行
            if (method.isAnnotationPresent(IgnoreAuth.class) ||
                    method.getDeclaringClass().isAnnotationPresent(IgnoreAuth.class)) {
                return true;
            }
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            Result<?> errorResult = Result.fail(401, MessageUtil.get("auth.missingHeader"));
            writeResult(response, errorResult);
            return false;
        }

        String token = authHeader.substring(7);
        try {
            DecodedJWT decodedJWT = jwtTokenService.verifyToken(token);

            Map<String, Claim> claims = decodedJWT.getClaims();
            String role = claimString(claims, "role");
            if ("user".equals(role)) {
                User user = User.builder()
                        .id(claimInteger(claims, "id"))
                        .userCode(claimString(claims, "userCode"))
                        .userName(claimString(claims, "userName"))
                        .companyName(claimString(claims, "companyName"))
                        .phone(claimString(claims, "phone"))
                        .position(claimString(claims, "position"))
                        .email(claimString(claims, "email"))
                        .openId(claims.containsKey("openId") ? claimString(claims, "openId") : "")
                        .build();
                UserContext.setUser(user);
            }
            return true;
        } catch (Exception e) {
            log.error("Token 验证失败: {}", e);
            Result<?> errorResult = Result.fail(401, MessageUtil.get("auth.tokenInvalid"));
            writeResult(response, errorResult);
            return false;
        }
    }


    private void writeResult(HttpServletResponse response, Result<?> result) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");

        String json = objectMapper.writeValueAsString(result);
        response.getWriter().write(json);
    }

    private String claimString(Map<String, Claim> claims, String key) {
        Claim claim = claims.get(key);
        return claim == null ? null : claim.asString();
    }

    private Integer claimInteger(Map<String, Claim> claims, String key) {
        Claim claim = claims.get(key);
        if (claim == null) {
            return null;
        }
        Integer intValue = claim.asInt();
        if (intValue != null) {
            return intValue;
        }
        Long longValue = claim.asLong();
        if (longValue != null) {
            return longValue.intValue();
        }
        String stringValue = claim.asString();
        return stringValue == null ? null : Integer.parseInt(stringValue);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 防止内存泄露
        UserContext.clear();
    }
}
