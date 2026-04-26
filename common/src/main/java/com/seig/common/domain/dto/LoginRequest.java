// common/src/main/java/com/seig/common/domain/dto/LoginRequest.java (更新)
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@Schema(description = "用户登录请求")
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户名或学号")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码")
    private String password;

    @NotNull(message = "角色不能为空")
    @Schema(description = "角色类型 (USER/ADMIN)")
    private String role; // USER or ADMIN
}