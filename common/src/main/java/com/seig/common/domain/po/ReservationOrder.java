package com.seig.common.domain.po;


import java.time.LocalDate;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class ReservationOrder {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="订单编号（全局唯一）")
    private String orderNo;
    @Schema(description="预约用户ID (关联 ordinary_user.id)")
    private Long userId;
    @Schema(description="预约的座位ID")
    private Long seatId;
    @Schema(description="所属区域ID（冗余，便于查询）")
    private Long areaId;
    @Schema(description="预约日期")
    private LocalDateTime reserveDate;
    @Schema(description="预约开始时间")
    private LocalDateTime startTime;
    @Schema(description="预约结束时间")
    private LocalDateTime endTime;
    @Schema(description="实际签到时间")
    private LocalDateTime actualStartTime;
    @Schema(description="实际结束/释放时间")
    private LocalDateTime actualEndTime;
    @Schema(description="订单状态（1:待签到, 2:使用中, 3:已完成, 4:已取消, 5:已过期, 6:违规）")
    private Integer status;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
