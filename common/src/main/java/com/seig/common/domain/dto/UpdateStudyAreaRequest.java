// common/src/main/java/com/seig/common/domain/dto/UpdateStudyAreaRequest.java
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
@Data
@Schema(description = "更新区域请求")
public class UpdateStudyAreaRequest {

    @NotBlank(message = "区域名称不能为空")
    @Size(max = 50, message = "区域名称长度不能超过50个字符")
    @Schema(description = "区域名称（如：三楼东区）")
    private String areaName;

    @Size(max = 100, message = "位置描述长度不能超过100个字符")
    @Schema(description = "具体位置描述")
    private String location;

    @NotNull(message = "开放时间不能为空")
    @JsonFormat(pattern = "HH:mm:ss")
    @Schema(description = "开放开始时间（如 08:00:00）")
    private LocalTime openTime;

    @NotNull(message = "关闭时间不能为空")
    @JsonFormat(pattern = "HH:mm:ss")
    @Schema(description = "关闭结束时间（如 22:00:00）")
    private LocalTime closeTime;

    @NotNull(message = "总座位数不能为空")
    @Schema(description = "总座位数")
    private Integer totalSeats;

    @NotNull(message = "状态不能为空")
    @Schema(description = "区域状态（0:关闭维护, 1:开放）")
    private Integer status;
}