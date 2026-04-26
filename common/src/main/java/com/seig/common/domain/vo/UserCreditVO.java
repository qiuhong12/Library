// common/src/main/java/com/seig/common/domain/vo/UserCreditVO.java
package com.seig.common.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "用户信用分视图对象")
public class UserCreditVO {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "当前信用分（初始分）")
    private Integer currentScore;

    @Schema(description = "信用等级（可计算得出）")
    private Integer level;

    @Schema(description = "最后更新时间")
    private LocalDateTime updateTime;
}