// common/src/main/java/com/seig/common/domain/dto/UpdateSeatRequest.java
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "更新座位请求")
public class UpdateSeatRequest {
    @NotBlank(message = "座位编号不能为空")
    @Size(max = 10, message = "座位编号长度不能超过10个字符")
    @Schema(description = "座位编号（如：A01）")
    private String seatNumber;

    @NotNull(message = "所属区域ID不能为空")
    @Schema(description = "所属区域ID")
    private Long areaId;

    @Schema(description = "座位类型（1:普通, 2:靠窗, 3:插座等）")
    private Integer type;

    @Schema(description = "座位状态（1:空闲, 2:预约未签到, 3:使用中, 4:离座中, 5:维修中, 6:不可用）")
    private Integer status;

    // 注意：通常不通过 DTO 更新 createTime, updateTime
}