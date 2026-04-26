package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CreditRule {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="行为类型（1:按时签到, 2:爽约, 3:提前离座, 4:占座不用）")
    private String actionType;
    @Schema(description="积分变化值（正数为加分，负数为扣分）")
    private Integer points;
    @Schema(description="规则描述")
    private String description;
    @Schema(description="是否启用")
    private Integer isEnabled;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
