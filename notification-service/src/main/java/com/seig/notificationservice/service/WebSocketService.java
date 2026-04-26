package com.seig.notificationservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class WebSocketService extends TextWebSocketHandler {

    // 存储用户ID与WebSocketSession的映射
    private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 从session中获取用户ID
        Long userId = getUserIdFromSession(session);
        if (userId != null) {
            userSessions.put(userId, session);
            log.info("用户WebSocket连接建立: userId={}", userId);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        // 从session中获取用户ID
        Long userId = getUserIdFromSession(session);
        if (userId != null) {
            userSessions.remove(userId);
            log.info("用户WebSocket连接关闭: userId={}", userId);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 处理前端发送的消息
        log.info("收到前端消息: {}", message.getPayload());
    }

    /**
     * 发送消息给指定用户
     * 
     * @param userId  用户ID
     * @param message 消息内容
     */
    public void sendMessageToUser(Long userId, Object message) {
        WebSocketSession session = userSessions.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(
                        new TextMessage(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(message)));
                log.info("消息已发送给用户: userId={}", userId);
            } catch (IOException e) {
                log.error("发送消息给用户失败: userId={}", userId, e);
            }
        } else {
            log.warn("用户未在线: userId={}", userId);
            // 可以考虑将消息存储为离线消息，待用户上线后再推送
        }
    }

    /**
     * 广播消息给所有在线用户
     * 
     * @param message 消息内容
     */
    public void broadcastMessage(Object message) {
        String messageStr;
        try {
            messageStr = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(message);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            log.error("消息序列化失败", e);
            return;
        }

        for (Map.Entry<Long, WebSocketSession> entry : userSessions.entrySet()) {
            WebSocketSession session = entry.getValue();
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(messageStr));
                } catch (IOException e) {
                    log.error("广播消息给用户失败: userId={}", entry.getKey(), e);
                }
            }
        }
        log.info("广播消息已发送给所有在线用户");
    }

    /**
     * 从session中获取用户ID
     * 
     * @param session WebSocketSession
     * @return 用户ID
     */
    private Long getUserIdFromSession(WebSocketSession session) {
        try {
            // 从session的URI参数中获取用户ID
            String uri = session.getUri().toString();
            if (uri.contains("userId")) {
                String[] parts = uri.split("userId=");
                if (parts.length > 1) {
                    String userIdStr = parts[1].split("&")[0];
                    return Long.parseLong(userIdStr);
                }
            }

            // 从session的属性中获取用户ID
            Object userIdObj = session.getAttributes().get("userId");
            if (userIdObj != null) {
                return Long.parseLong(userIdObj.toString());
            }
        } catch (Exception e) {
            log.error("从session中获取用户ID失败", e);
        }

        return null;
    }
}
