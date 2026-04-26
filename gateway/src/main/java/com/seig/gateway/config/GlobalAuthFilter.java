package com.seig.gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class GlobalAuthFilter implements GlobalFilter, Ordered {

    // 从配置文件读取密钥 (强烈建议从配置中心或环境变量读取)
    @Value("${jwt.secret:mySecretKeyMustBeLongerThan256BitsForHS512}") // 默认值仅为示例，必须修改！
    private String jwtSecret;

    // 从配置文件读取白名单路径
    @Value("#{'${jwt.white-list:/user/login,/user/register,/admin/login}'.split(',')}")
    private List<String> whiteList;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 检查是否在白名单中
        if (isPathInWhiteList(path)) {
            // 白名单路径，直接放行
            return chain.filter(exchange);
        }

        // 获取请求头中的 Authorization
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            // 缺少或格式不正确的 Token
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        String token = authHeader.substring(7); // 去掉 "Bearer " 前缀

        try {
            // 解析 JWT Token
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Jws<Claims> claimsJws = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token);

            // Token 有效，可以将用户信息放入请求头传递给下游服务 (可选)
            Claims claims = claimsJws.getBody();
            String userId = claims.getSubject(); // 假设 subject 存放了 userId
            String role = (String) claims.get("role"); // 假设 role 也存放在 token 中
            String username = (String) claims.get("username");
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-User-Id", userId)
                    .header("X-User-Name", username)
                    .header("X-User-Role", role)
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

            // Token 有效，继续执行
            return chain.filter(mutatedExchange);
        } catch (Exception e) {
            // Token 无效
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    private boolean isPathInWhiteList(String path) {
        // 检查路径是否匹配白名单中的任何一项
        return whiteList.stream().anyMatch(whitePath -> path.startsWith(whitePath));
    }

    @Override
    public int getOrder() {
        // 设置过滤器顺序，值越小优先级越高
        // -1 保证在路由过滤器之前执行
        return -1;
    }
}