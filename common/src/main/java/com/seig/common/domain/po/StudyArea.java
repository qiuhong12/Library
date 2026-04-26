package com.seig.common.domain.po;


import java.time.LocalTime;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class StudyArea {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="区域名称（如：三楼东区）")
    private String areaName;
    @Schema(description="具体位置描述")
    private String location;
    @Schema(description="开放开始时间（如 08:00）")
    private LocalTime openTime;
    @Schema(description="关闭结束时间（如 22:00）")
    private LocalTime closeTime;
    @Schema(description="总座位数")
    private Integer totalSeats;
    @Schema(description="当前可用座位数（冗余字段）")
    private Integer availableSeats;
    @Schema(description="区域状态（0:关闭维护, 1:开放）")
    private Integer status;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
