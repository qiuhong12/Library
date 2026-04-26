package com.seig.notificationservice.config;

import com.seig.notificationservice.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private WebSocketService webSocketService;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 配置WebSocket端点，允许前端通过 /ws/notification 连接
        registry.addHandler(webSocketService, "/ws/notification")
                .setAllowedOrigins("*"); // 允许所有来源的连接，生产环境应该限制
    }
}
