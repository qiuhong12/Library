
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "创建座位请求")
public class CreateSeatRequest {
    @NotBlank(message = "座位编号不能为空")
    @Size(max = 10, message = "座位编号长度不能超过10个字符")
    @Schema(description = "座位编号（如：A01）")
    private String seatNumber;

    @NotNull(message = "所属区域ID不能为空")
    @Schema(description = "所属区域ID")
    private Long areaId;

    @Schema(description = "座位类型（1:普通, 2:靠窗, 3:插座等）")
    private Integer type; // 可选

    // 注意：创建时通常不直接设置状态，由业务逻辑决定，但可以设置默认值
    // private Integer status;

    // 注意：创建时通常不设置 isDeleted，由业务逻辑决定，但可以设置默认值
    // private Integer isDeleted;
}