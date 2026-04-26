package com.seig.notificationservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.Announcement;
import com.seig.common.domain.po.UserNotification;
import com.seig.common.util.Result;
import com.seig.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notification")
@Tag(name = "通知管理", description = "系统公告和用户通知相关接口")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/announcements")
    @Operation(summary = "查询公告列表")
    public Result<List<Announcement>> getAllAnnouncements() {
        List<Announcement> announcements = notificationService.getAllAnnouncements();
        return Result.success(announcements);
    }

    @GetMapping("/announcements/{id}")
    @Operation(summary = "查询公告详情")
    public Result<Announcement> getAnnouncementById(@PathVariable Long id) {
        Announcement announcement = notificationService.getAnnouncementById(id);
        if (announcement != null) {
            return Result.success(announcement);
        } else {
            return Result.error("公告不存在");
        }
    }

    @PostMapping("/announcements")
    @Operation(summary = "创建公告（管理员）")
    public Result<Announcement> createAnnouncement(
            @RequestHeader("X-Admin-Id") Long adminId,
            @RequestBody Announcement announcement) {
        announcement.setPublisherId(adminId);
        Announcement created = notificationService.createAnnouncement(announcement);
        return Result.success("创建成功", created);
    }

    @PutMapping("/announcements/{id}")
    @Operation(summary = "更新公告（管理员）")
    public Result<String> updateAnnouncement(@PathVariable Long id, @RequestBody Announcement announcement) {
        boolean success = notificationService.updateAnnouncement(id, announcement);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @DeleteMapping("/announcements/{id}")
    @Operation(summary = "删除公告（管理员）")
    public Result<String> deleteAnnouncement(@PathVariable Long id) {
        boolean success = notificationService.deleteAnnouncement(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }

    @GetMapping("/notifications/me")
    @Operation(summary = "查询我的通知")
    public Result<Page<UserNotification>> getMyNotifications(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<UserNotification> page = notificationService.getUserNotifications(userId, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/notifications/{id}/read")
    @Operation(summary = "标记通知为已读")
    public Result<String> markAsRead(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        boolean success = notificationService.markAsRead(id, userId);
        if (success) {
            return Result.success("标记成功");
        } else {
            return Result.error("标记失败");
        }
    }

    @PutMapping("/notifications/read-all")
    @Operation(summary = "标记所有通知为已读")
    public Result<String> markAllAsRead(@RequestHeader("X-User-Id") Long userId) {
        boolean success = notificationService.markAllAsRead(userId);
        if (success) {
            return Result.success("标记成功");
        } else {
            return Result.error("标记失败");
        }
    }

    @PostMapping("/send-checkin-success")
    @Operation(summary = "发送签到成功通知")
    public Result<String> sendCheckinSuccessNotification(
            @RequestParam Long userId,
            @RequestParam Long reservationId,
            @RequestParam String seatNumber,
            @RequestParam String areaName,
            @RequestParam String reservationDuration,
            @RequestParam String endTime,
            @RequestParam int creditPoints) {
        notificationService.sendCheckinSuccessNotification(userId, reservationId, seatNumber, areaName,
                reservationDuration, endTime, creditPoints);
        return Result.success("通知发送成功");
    }

    @PostMapping("/send-end-time-reminder")
    @Operation(summary = "发送预约结束时间提醒")
    public Result<String> sendEndTimeReminder(
            @RequestParam Long userId,
            @RequestParam Long reservationId,
            @RequestParam String seatNumber,
            @RequestParam String endTime) {
        notificationService.sendEndTimeReminder(userId, reservationId, seatNumber, endTime);
        return Result.success("提醒发送成功");
    }

    @PostMapping("/send-reservation-success")
    @Operation(summary = "发送预约成功通知")
    public Result<String> sendReservationSuccessNotification(
            @RequestParam Long userId,
            @RequestParam Long reservationId,
            @RequestParam String seatNumber,
            @RequestParam String areaName,
            @RequestParam String reserveDate,
            @RequestParam String startTime,
            @RequestParam String endTime) {
        notificationService.sendReservationSuccessNotification(userId, reservationId, seatNumber, areaName, reserveDate,
                startTime, endTime);
        return Result.success("通知发送成功");
    }
}