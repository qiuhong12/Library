// common/src/main/java/com/seig/common/domain/vo/SeatStatusVO.java
package com.seig.common.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "座位状态视图对象")
public class SeatStatusVO {

    @Schema(description = "座位ID")
    private Long id;

    @Schema(description = "座位编号（如：A01）")
    private String seatNumber;

    @Schema(description = "座位类型（1:普通, 2:靠窗, 3:插座等）")
    private Integer type;

    @Schema(description = "座位状态（1:空闲, 2:预约未签到, 3:使用中, 4:离座中, 5:维修中, 6:不可用）")
    private Integer status;


}