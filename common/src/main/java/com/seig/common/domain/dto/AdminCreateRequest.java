
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "创建管理员请求")
public class AdminCreateRequest {

    @NotBlank(message = "管理员工号不能为空")
    @Pattern(regexp = "^ADM\\d{3}$", message = "管理员工号格式不正确，应为 ADM 后跟三位数字")
    @Schema(description = "管理员工号")
    private String adminCode;

    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50个字符")
    @Schema(description = "用户名（可显示姓名）")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度应在6-20位之间")
    @Schema(description = "密码")
    private String password;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号码格式不正确")
    @Schema(description = "手机号码")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Schema(description = "邮箱")
    private String email;

    @NotNull(message = "状态不能为空")
    @Schema(description = "状态（0:禁用, 1:正常）")
    private Integer status;
}