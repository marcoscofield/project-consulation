package com.project.consulation.compent;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;

@Service
public class JwtTokenService {

    @Value("${jwt.secret}")
    private String secret;
    @Value("${jwt.expire}")
    private long expireMs;
    @Value("${jwt.issuer}")
    private String issuer;
    /**
     * 生成 Token
     */
    public String generateToken(String subject, Map<String, Object> claims) {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        Date now = new Date();
        Date expireAt = new Date(System.currentTimeMillis() + expireMs);

        com.auth0.jwt.JWTCreator.Builder builder = JWT.create()
                .withSubject(subject)
                .withIssuer(issuer)
                .withIssuedAt(now)
                .withExpiresAt(expireAt);

        if (claims != null) {
            claims.forEach((k, v) -> {
                if (v instanceof Boolean) builder.withClaim(k, (Boolean) v);
                else if (v instanceof Integer) builder.withClaim(k, (Integer) v);
                else if (v instanceof Long) builder.withClaim(k, (Long) v);
                else if (v instanceof Double) builder.withClaim(k, (Double) v);
                else if (v instanceof String) builder.withClaim(k, (String) v);
            });
        }

        return builder.sign(algorithm);
    }

    /**
     * 校验并解析 Token
     */
    public DecodedJWT verifyToken(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            JWTVerifier verifier = JWT.require(algorithm)
                    .withIssuer(issuer)
                    .build();
            return verifier.verify(token);
        } catch (JWTVerificationException e) {
            throw new RuntimeException("Token 验证失败: " + e.getMessage());
        }
    }

    /**
     * 从 Token 获取 subject
     */
    public String getSubject(String token) {
        return verifyToken(token).getSubject();
    }

    /**
     * 从 Token 获取自定义 Claim
     */
    public String getClaim(String token, String key) {
        Claim claim = verifyToken(token).getClaim(key);
        return claim.isNull() ? null : claim.asString();
    }
}
