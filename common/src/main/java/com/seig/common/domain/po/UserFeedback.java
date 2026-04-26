package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.*;

@Data
@TableName("user_feedback")
public class UserFeedback {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="提交用户ID (关联 ordinary_user.id)")
    private Long userId;
    @Schema(description="反馈类型（consultation, complaint）")
    @TableField("feedback_type")
    private String feedbackType;
    @Schema(description="问题描述")
    private String content;
    @Schema(description="联系方式（电话/邮箱）")
    @TableField("contact_info")
    private String contactInfo;
    @Schema(description="处理状态（1:待处理, 2:处理中, 3:已回复, 4:已关闭）")
    private Integer status;
    @Schema(description="处理编号（对外可见）")
    private String processNumber;
    @Schema(description="处理管理员ID (关联 admin.id)")
    private Long handlerId;
    @Schema(description="管理员回复内容")
    private String replyContent;
    @Schema(description="回复时间")
    private LocalDateTime replyTime;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
