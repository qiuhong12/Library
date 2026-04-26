package com.seig.notificationservice.consumer;

import com.seig.common.domain.po.Announcement;
import com.seig.common.domain.po.UserNotification;
import com.seig.notificationservice.config.RabbitMQConfig;
import com.seig.notificationservice.service.WebSocketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RabbitMQConsumer {

    @Autowired
    private WebSocketService webSocketService;

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consumeNotification(UserNotification notification) {
        try {
            log.info("接收到用户通知消息: userId={}, title={}", notification.getUserId(), notification.getTitle());

            // 通过WebSocket推送给用户
            webSocketService.sendMessageToUser(notification.getUserId(), notification);

            log.info("用户通知已推送给用户: userId={}", notification.getUserId());
        } catch (Exception e) {
            log.error("消费用户通知消息失败", e);
        }
    }

    @RabbitListener(queues = RabbitMQConfig.ANNOUNCEMENT_QUEUE)
    public void consumeAnnouncement(Announcement announcement) {
        try {
            log.info("接收到公告消息: announcementId={}, title={}", announcement.getId(), announcement.getTitle());

            // 通过WebSocket推送给所有在线用户
            webSocketService.broadcastMessage(announcement);

            log.info("公告已推送给所有用户: announcementId={}", announcement.getId());
        } catch (Exception e) {
            log.error("消费公告消息失败", e);
        }
    }
}
