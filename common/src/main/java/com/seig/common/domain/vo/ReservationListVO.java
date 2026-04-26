// common/src/main/java/com/seig/common/domain/vo/ReservationListVO.java
package com.seig.common.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "我的预约列表项")
public class ReservationListVO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "座位ID")
    private Long seatId;

    @Schema(description = "座位编号（如：A01）")
    private String seatNumber;

    @Schema(description = "区域ID")
    private Long areaId;
    @Schema(description = "区域名称")
    private String areaName;
    @Schema(description = "日期")
    private LocalDateTime reserveDate;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;


    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "订单状态码")
    private Integer statusCode;

    @Schema(description = "订单状态描述")
    private String statusDesc;
}