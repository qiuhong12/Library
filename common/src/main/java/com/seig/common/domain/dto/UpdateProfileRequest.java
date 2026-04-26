
package com.seig.common.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "更新用户个人信息请求")
public class UpdateProfileRequest {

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