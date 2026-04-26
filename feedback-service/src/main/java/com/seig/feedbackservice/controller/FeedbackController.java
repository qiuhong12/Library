package com.seig.feedbackservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.UserFeedback;
import com.seig.common.util.Result;
import com.seig.feedbackservice.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/feedback")
@Tag(name = "反馈管理", description = "用户咨询与投诉相关接口")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    @GetMapping
    @Operation(summary = "查询反馈列表（管理员）")
    public Result<Page<UserFeedback>> getFeedbackList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        Page<UserFeedback> page = feedbackService.getFeedbackList(pageNum, pageSize);
        return Result.success(page);
    }

    @GetMapping("/me")
    @Operation(summary = "查询我的反馈")
    public Result<Page<UserFeedback>> getMyFeedback(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<UserFeedback> page = feedbackService.getMyFeedback(userId, pageNum, pageSize);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询反馈详情")
    public Result<UserFeedback> getFeedbackById(@PathVariable Long id) {
        UserFeedback feedback = feedbackService.getFeedbackById(id);
        if (feedback != null) {
            return Result.success(feedback);
        } else {
            return Result.error("反馈不存在");
        }
    }

    @PostMapping
    @Operation(summary = "提交反馈")
    public Result<UserFeedback> createFeedback(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody UserFeedback feedback) {
        feedback.setUserId(userId); // 设置用户ID
        // if (feedback.getFeedbackType() == null ||
        // feedback.getFeedbackType().trim().isEmpty()) {
        // return Result.error("反馈类型不能为空");
        // }
        System.out.println("DEBUG: Received feedback object:");
        System.out.println("  userId: " + userId);
        System.out.println("  feedbackType: " + feedback.getFeedbackType());
        System.out.println("  content: " + feedback.getContent());
        System.out.println("  contactInfo: " + feedback.getContactInfo());
        System.out.println("  contactInfo is null: " + (feedback.getContactInfo() == null));
        System.out.println("  contactInfo length: "
                + (feedback.getContactInfo() != null ? feedback.getContactInfo().length() : "null"));

        if (feedback.getContactInfo() != null && !feedback.getContactInfo().trim().isEmpty()) {
            // 验证联系方式格式
            if (!isValidContactInfo(feedback.getContactInfo().trim())) {
                return Result.error("联系方式格式不正确，应为手机号、邮箱或固定电话格式");
            }
        }
        if (feedback.getProcessNumber() == null || feedback.getProcessNumber().isEmpty()) {
            feedback.setProcessNumber("FB" + java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        }

        UserFeedback created = feedbackService.createFeedback(feedback);
        return Result.success("提交成功", created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新反馈")
    public Result<String> updateFeedback(@PathVariable Long id, @RequestBody UserFeedback feedback) {
        boolean success = feedbackService.updateFeedback(id, feedback);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @PutMapping("/{id}/reply")
    @Operation(summary = "回复反馈（管理员）")
    public Result<String> replyFeedback(
            @PathVariable Long id,
            @RequestParam Long adminId,
            @RequestParam String replyContent) {
        boolean success = feedbackService.replyFeedback(id, adminId, replyContent);
        if (success) {
            return Result.success("回复成功");
        } else {
            return Result.error("回复失败");
        }
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "更新处理状态（管理员）")
    public Result<String> updateStatus(
            @PathVariable Long id,
            @RequestParam Integer status) {
        boolean success = feedbackService.updateStatus(id, status);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除反馈（管理员）")
    public Result<String> deleteFeedback(@PathVariable Long id) {
        boolean success = feedbackService.deleteFeedback(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }

    @GetMapping("/search")
    @Operation(summary = "搜索反馈")
    public Result<Page<UserFeedback>> searchFeedback(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<UserFeedback> page = feedbackService.searchFeedback(keyword, pageNum, pageSize);
        return Result.success(page);
    }

    @GetMapping("/pending-count")
    @Operation(summary = "获取待处理反馈数量")
    public Result<Long> getPendingFeedbackCount() {
        long count = feedbackService.getPendingFeedbackCount();
        return Result.success(count);
    }

    private boolean isValidContactInfo(String contactInfo) {
        // 手机号、邮箱、固话的正则表达式
        String regex = "^(1[3-9]\\d{9}|[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}|\\d{3,4}-\\d{7,8})$";
        return contactInfo.matches(regex);
    }
}
