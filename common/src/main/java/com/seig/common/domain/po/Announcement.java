package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class Announcement {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="公告标题")
    private String title;
    @Schema(description="公告内容")
    private String content;
    @Schema(description="发布时间")
    private LocalDateTime publishTime;
    @Schema(description="生效范围（ALL:全体, AREA:指定区域）")
    private String effectiveScope;
    @Schema(description="目标区域ID列表（JSON数组字符串）")
    private String targetAreaIds;
    @Schema(description="是否已发布（0:草稿, 1:已发布）")
    private Integer isPublished;
    @Schema(description="发布人（管理员）ID (关联 admin.id)")
    private Long publisherId;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
