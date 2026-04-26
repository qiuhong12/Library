package com.seig.notificationservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.Announcement;
import com.seig.common.domain.po.UserNotification;

import java.util.List;

public interface NotificationService {

        List<Announcement> getAllAnnouncements();

        Announcement getAnnouncementById(Long id);

        Announcement createAnnouncement(Announcement announcement);

        boolean updateAnnouncement(Long id, Announcement announcement);

        boolean deleteAnnouncement(Long id);

        Page<UserNotification> getUserNotifications(Long userId, Integer pageNum, Integer pageSize);

        boolean markAsRead(Long notificationId, Long userId);

        boolean markAllAsRead(Long userId);

        void sendNotificationToUsers(Long announcementId, List<Long> userIds);

        void sendNotificationToAllUsers(Long announcementId);

        void sendCheckinSuccessNotification(Long userId, Long reservationId, String seatNumber, String areaName,
                        String reservationDuration, String endTime, int creditPoints);

        void sendEndTimeReminder(Long userId, Long reservationId, String seatNumber, String endTime);

        void sendReservationSuccessNotification(Long userId, Long reservationId, String seatNumber, String areaName,
                        String reserveDate, String startTime, String endTime);
}
