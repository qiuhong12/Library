package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class UserCredit {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="用户ID (关联 ordinary_user.id)")
    private Long userId;
    @Schema(description="当前信用分（初始分）")
    private Integer currentScore;
    @Schema(description="信用等级（可计算得出）")
    private Integer level;
    @Schema(description="最后更新时间")
    private LocalDateTime updateTime;
}
