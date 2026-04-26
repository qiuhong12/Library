package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class UserNotification {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="接收用户ID (关联 ordinary_user.id)")
    private Long userId;
    @Schema(description="关联的公告ID（可为空）")
    private Long announcementId;
    @Schema(description="通知标题")
    private String title;
    @Schema(description="通知内容")
    private String content;
    @Schema(description="通知类型（1:公告, 2:预约结果, 3:反馈回复等）")
    private Integer type;
    @Schema(description="是否已读（0:未读, 1:已读）")
    private Integer isRead;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
}
