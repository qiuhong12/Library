// common/src/main/java/com/seig/common/domain/dto/CreateReservationRequest.java
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Schema(description = "创建预约请求")
public class CreateReservationRequest {

    @Schema(description = "座位ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long seatId;

    @Schema(description = "预约日期", requiredMode = Schema.RequiredMode.REQUIRED, example = "2025-12-20")
    private LocalDate reserveDate; //  用户选择的日期

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endTime;
}