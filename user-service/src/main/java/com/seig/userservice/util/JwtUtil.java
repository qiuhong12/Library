package com.seig.userservice.util;



import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

    public static String generateToken(String userId, String username, String role, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role); // 将角色信息放入 Token

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + 86400000); // 1天后过期

        return Jwts.builder()
                .setClaims(claims) // 放入自定义声明
                .setSubject(userId) // 将用户ID作为 subject
                .setIssuedAt(new Date()) // 签发时间
                .setExpiration(expiryDate) // 过期时间
                .signWith(key) // 签名
                .compact();
    }

    public static Claims parseToken(String token, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        Jws<Claims> claimsJws = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token);
        return claimsJws.getBody();
    }
}