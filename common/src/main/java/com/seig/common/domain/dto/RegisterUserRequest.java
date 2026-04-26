// common/src/main/java/com/seig/common/domain/dto/RegisterUserRequest.java (更新)
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "用户注册请求")
public class RegisterUserRequest {

    @NotBlank(message = "学号不能为空")
    @Pattern(regexp = "^\\d{8,}$", message = "学号格式不正确")
    @Schema(description = "学号（唯一标识）")
    private String studentId;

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

    @Size(max = 50, message = "院系名称长度不能超过50个字符")
    @Schema(description = "所属院系/专业")
    private String department;

    @Size(max = 10, message = "年级长度不能超过10个字符")
    @Schema(description = "年级（如：大一）")
    private String grade;
}