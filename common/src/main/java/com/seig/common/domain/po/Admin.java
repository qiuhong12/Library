package com.seig.common.domain.po;


import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class Admin {
    @Schema(description="主键ID")
    private Long id;
    @Schema(description="管理员工号")
    private String adminCode;
    @Schema(description="用户名（可显示姓名）")
    private String username;
    @Schema(description="加密后的密码")
    private String password;
    @Schema(description="手机号码")
    private String phone;
    @Schema(description="邮箱")
    private String email;
    @Schema(description="状态（0:禁用, 1:正常）")
    private Integer status;
    @Schema(description="创建时间")
    private LocalDateTime createTime;
    @Schema(description="更新时间")
    private LocalDateTime updateTime;
}
