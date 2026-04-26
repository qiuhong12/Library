// common/src/main/java/com/seig/common/domain/vo/ReservationVO.java
package com.seig.common.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "预约详情视图对象")
public class ReservationVO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "座位id")
    private Long seatId;
    @Schema(description = "座位编号")
    private String seatNumber; // 新增（非实体字段，仅 VO 展示用）
    @Schema(description = "区域名称") // 注意：需关联查询，VO 中仅定义字段
    private String areaName;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "实际签到时间")
    private LocalDateTime actualStartTime;

    @Schema(description = "订单状态描述")
    private String statusDesc;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}