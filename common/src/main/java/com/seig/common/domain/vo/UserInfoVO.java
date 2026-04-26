// common/src/main/java/com/seig/common/domain/vo/UserInfoVO.java
package com.seig.common.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data

@Schema(description = "用户信息视图对象")
public class UserInfoVO {

    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "学号（唯一标识）")
    private String studentId;

    @Schema(description = "用户名（可显示姓名）")
    private String username;

    @Schema(description = "手机号码")
    private String phone;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "所属院系/专业")
    private String department;

    @Schema(description = "年级（如：大一）")
    private String grade;

    @Schema(description = "状态（0:禁用, 1:正常）")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}