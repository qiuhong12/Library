package com.seig.notificationservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.Announcement;
import com.seig.common.domain.po.UserNotification;
import com.seig.common.domain.vo.Result;
import com.seig.notificationservice.client.FeignReservationClient;
import com.seig.notificationservice.client.FeignSearchClient;
import com.seig.notificationservice.mapper.AnnouncementMapper;
import com.seig.notificationservice.mapper.UserNotificationMapper;
import com.seig.notificationservice.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private UserNotificationMapper userNotificationMapper;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private FeignReservationClient reservationClient;

    @Autowired
    private FeignSearchClient searchClient;

    @Override
    public List<Announcement> getAllAnnouncements() {
        QueryWrapper<Announcement> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("is_published", 1)
                .orderByDesc("publish_time");
        return announcementMapper.selectList(queryWrapper);
    }

    @Override
    public Announcement getAnnouncementById(Long id) {
        return announcementMapper.selectById(id);
    }

    @Override
    public Announcement createAnnouncement(Announcement announcement) {

        announcement.setPublishTime(LocalDateTime.now());
        announcement.setCreateTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());
        announcement.setIsPublished(1);

        // 在事务中保存公告
        saveAnnouncement(announcement);

        // 事务提交后，发布公告和索引
        if (announcement.getIsPublished() == 1) {
            publishAnnouncement(announcement);
        }

        // 索引公告到Elasticsearch
        try {
            Result<Void> result = searchClient.indexAnnouncement(announcement.getId());
            if (result != null && result.getCode() == 200) {
                log.info("公告索引成功: announcementId={}", announcement.getId());
            } else {
                log.error("公告索引失败: announcementId={}", announcement.getId());
            }
        } catch (Exception e) {
            log.error("公告索引异常: announcementId={}, error={}", announcement.getId(), e.getMessage());
        }

        return announcement;
    }

    @Transactional
    private void saveAnnouncement(Announcement announcement) {
        announcementMapper.insert(announcement);
    }

    @Override
    public boolean updateAnnouncement(Long id, Announcement announcement) {
        announcement.setId(id);
        announcement.setUpdateTime(LocalDateTime.now());

        // 在事务中更新公告
        int rows = updateAnnouncementInTransaction(announcement);

        if (rows > 0 && announcement.getIsPublished() == 1) {
            Announcement updated = announcementMapper.selectById(id);
            publishAnnouncement(updated);
        }

        // 索引公告到Elasticsearch
        if (rows > 0) {
            try {
                Result<Void> result = searchClient.indexAnnouncement(id);
                if (result != null && result.getCode() == 200) {
                    log.info("公告索引成功: announcementId={}", id);
                } else {
                    log.error("公告索引失败: announcementId={}", id);
                }
            } catch (Exception e) {
                log.error("公告索引异常: announcementId={}, error={}", id, e.getMessage());
            }
        }

        return rows > 0;
    }

    @Transactional
    private int updateAnnouncementInTransaction(Announcement announcement) {
        return announcementMapper.updateById(announcement);
    }

    @Override
    public boolean deleteAnnouncement(Long id) {
        // 在事务中删除公告
        int rows = deleteAnnouncementInTransaction(id);

        // 事务提交后，从Elasticsearch删除公告
        if (rows > 0) {
            try {
                Result<Void> result = searchClient.deleteAnnouncementFromIndex(id);
                if (result != null && result.getCode() == 200) {
                    log.info("公告从索引删除成功: announcementId={}", id);
                } else {
                    log.error("公告从索引删除失败: announcementId={}", id);
                }
            } catch (Exception e) {
                log.error("公告从索引删除异常: announcementId={}, error={}", id, e.getMessage());
            }
        }

        return rows > 0;
    }
    
    @Transactional
    private int deleteAnnouncementInTransaction(Long id) {
        return announcementMapper.deleteById(id);
    }

    @Override
    public Page<UserNotification> getUserNotifications(Long userId, Integer pageNum, Integer pageSize) {
        Page<UserNotification> page = new Page<>(pageNum, pageSize);
        QueryWrapper<UserNotification> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return userNotificationMapper.selectPage(page, queryWrapper);
    }

    @Override
    @Transactional
    public boolean markAsRead(Long notificationId, Long userId) {
        UserNotification notification = userNotificationMapper.selectById(notificationId);
        if (notification != null && notification.getUserId().equals(userId)) {
            notification.setIsRead(1);
            int rows = userNotificationMapper.updateById(notification);
            return rows > 0;
        }
        return false;
    }

    @Override
    @Transactional
    public boolean markAllAsRead(Long userId) {
        QueryWrapper<UserNotification> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .eq("is_read", 0);

        UserNotification update = new UserNotification();
        update.setIsRead(1);

        int rows = userNotificationMapper.update(update, queryWrapper);
        return rows > 0;
    }

    @Override
    @Transactional
    public void sendNotificationToUsers(Long announcementId, List<Long> userIds) {
        Announcement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            return;
        }

        for (Long userId : userIds) {
            UserNotification notification = new UserNotification();
            notification.setUserId(userId);
            notification.setAnnouncementId(announcementId);
            notification.setTitle(announcement.getTitle());
            notification.setContent(announcement.getContent());
            notification.setType(1);
            notification.setIsRead(0);
            notification.setCreateTime(LocalDateTime.now());
            userNotificationMapper.insert(notification);

            sendToRabbitMQ(notification);
        }
    }

    @Override
    @Transactional
    public void sendNotificationToAllUsers(Long announcementId) {
        Announcement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            return;
        }

        log.info("公共公告已发布，所有用户可以直接查看: announcementId={}, title={}",
                announcementId, announcement.getTitle());

        sendToRabbitMQ(announcement);
    }

    private void publishAnnouncement(Announcement announcement) {
        if ("ALL".equals(announcement.getEffectiveScope())) {
            sendNotificationToAllUsers(announcement.getId());
        } else if ("AREA".equals(announcement.getEffectiveScope()) && announcement.getTargetAreaIds() != null) {
            String[] areaIdStrs = announcement.getTargetAreaIds().split(",");
            for (String areaIdStr : areaIdStrs) {
                try {
                    Long areaId = Long.parseLong(areaIdStr.trim());
                    log.info("公告发布到区域: {}", areaId);

                    // 获取该区域内有有效预约的用户ID列表
                    Result<List<Long>> result = reservationClient.getUsersWithValidReservationsInArea(areaId);
                    if (result != null && result.getData() != null && !result.getData().isEmpty()) {
                        List<Long> userIds = result.getData();
                        log.info("区域 {} 内有 {} 个用户有有效预约", areaId, userIds.size());
                        // 发送通知给这些用户
                        sendNotificationToUsers(announcement.getId(), userIds);
                    } else {
                        log.info("区域 {} 内没有用户有有效预约", areaId);
                    }
                } catch (NumberFormatException e) {
                    log.error("区域ID格式错误: {}", areaIdStr, e);
                } catch (Exception e) {
                    log.error("获取区域用户失败, areaId: {}", areaIdStr, e);
                }
            }
        }
    }

    private void sendToRabbitMQ(UserNotification notification) {
        try {
            // 使用JSON格式发送消息
            rabbitTemplate.convertAndSend("notification.exchange", "notification.routing.key", notification);
            log.info("用户通知已发送到RabbitMQ: userId={}, title={}", notification.getUserId(), notification.getTitle());
        } catch (Exception e) {
            log.error("发送通知到RabbitMQ失败", e);
        }
    }

    private void sendToRabbitMQ(Announcement announcement) {
        try {
            // 使用JSON格式发送消息
            rabbitTemplate.convertAndSend("announcement.exchange", "announcement.routing.key", announcement);
            log.info("公共公告已发送到RabbitMQ: announcementId={}, title={}", announcement.getId(), announcement.getTitle());
        } catch (Exception e) {
            log.error("发送公告到RabbitMQ失败", e);
        }
    }

    @Override
    public void sendCheckinSuccessNotification(Long userId, Long reservationId, String seatNumber, String areaName,
            String reservationDuration, String endTime, int creditPoints) {
        // 创建签到成功通知
        UserNotification notification = new UserNotification();
        notification.setUserId(userId);
        notification.setTitle("签到成功通知");
        notification.setContent(String.format("您已成功签到，座位号：%s，区域：%s，预约时长：%s，结束时间：%s，本次签到获得积分：%d分",
                seatNumber, areaName, reservationDuration, endTime, creditPoints));
        notification.setType(2); // 2表示签到通知
        notification.setIsRead(0);
        notification.setCreateTime(java.time.LocalDateTime.now());

        // 保存通知到数据库
        userNotificationMapper.insert(notification);

        // 发送到RabbitMQ
        sendToRabbitMQ(notification);

        log.info("签到成功通知已发送: userId={}, reservationId={}, seatNumber={}", userId, reservationId, seatNumber);
    }

    @Override
    public void sendEndTimeReminder(Long userId, Long reservationId, String seatNumber, String endTime) {
        // 创建预约结束时间提醒
        UserNotification notification = new UserNotification();
        notification.setUserId(userId);
        notification.setTitle("预约结束时间提醒");
        notification.setContent(String.format("您的预约即将结束，座位号：%s，结束时间：%s，请及时离开，感谢使用！",
                seatNumber, endTime));
        notification.setType(3); // 3表示结束时间提醒
        notification.setIsRead(0);
        notification.setCreateTime(java.time.LocalDateTime.now());

        // 保存通知到数据库
        userNotificationMapper.insert(notification);

        // 发送到RabbitMQ
        sendToRabbitMQ(notification);

        log.info("预约结束时间提醒已发送: userId={}, reservationId={}, seatNumber={}", userId, reservationId, seatNumber);
    }

    @Override
    public void sendReservationSuccessNotification(Long userId, Long reservationId, String seatNumber, String areaName,
            String reserveDate, String startTime, String endTime) {
        // 创建预约成功通知
        UserNotification notification = new UserNotification();
        notification.setUserId(userId);
        notification.setTitle("预约成功通知");
        notification.setContent(String.format("您已成功预约座位，座位号：%s，区域：%s，预约日期：%s，开始时间：%s，结束时间：%s，请按时签到使用！",
                seatNumber, areaName, reserveDate, startTime, endTime));
        notification.setType(4); // 4表示预约成功通知
        notification.setIsRead(0);
        notification.setCreateTime(java.time.LocalDateTime.now());

        // 保存通知到数据库
        userNotificationMapper.insert(notification);

        // 发送到RabbitMQ
        sendToRabbitMQ(notification);

        log.info("预约成功通知已发送: userId={}, reservationId={}, seatNumber={}", userId, reservationId, seatNumber);
    }
}
