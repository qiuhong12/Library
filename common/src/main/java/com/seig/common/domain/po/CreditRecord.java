package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CreditRecord {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="用户ID (关联 ordinary_user.id)")
    private Long userId;
    @Schema(description="关联的规则ID")
    private Long ruleId;
    @Schema(description="变动分数")
    private Integer changePoints;
    @Schema(description="变动后总分")
    private Integer currentTotal;
    @Schema(description="来源类型（e.g., RESERVATION, ADMIN_ADJUST）")
    private String sourceType;
    @Schema(description="来源ID（如订单号）")
    private String sourceId;
    @Schema(description="备注")
    private String remark;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
}
