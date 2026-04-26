// user-service/src/main/java/com/seig/userservice/controller/AdminController.java
package com.seig.userservice.controller;

import com.seig.common.domain.dto.AdminCreateRequest;
import com.seig.common.domain.dto.AdminUpdateRequest;
import com.seig.common.domain.dto.LoginRequest;
import com.seig.common.domain.po.Admin;
import com.seig.common.domain.vo.AdminInfoVO;
import com.seig.common.util.Result;
import com.seig.userservice.service.AdminService;
import com.seig.userservice.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin") // 管理员相关接口
@Tag(name = "管理员管理", description = "管理员增删改查相关接口")
public class AdminController {

    @Autowired
    private AdminService adminService;
    @Value("${jwt.secret}")
    private String jwtSecret;
    @GetMapping("/{id}")
    @Operation(summary = "获取管理员信息")
    public Result<AdminInfoVO> getAdmin(@PathVariable Long id) {
        AdminInfoVO admin = adminService.getAdminById(id);
        if (admin != null) {
            return Result.success(admin);
        } else {
            return Result.error("管理员不存在");
        }
    }

    @PostMapping
    @Operation(summary = "创建管理员")
    public Result<Long> createAdmin(@RequestBody @Valid AdminCreateRequest request) {
        Long newId = adminService.createAdmin(request);
        if (newId != null) {
            return Result.success("创建成功", newId);
        } else {
            return Result.error("创建失败，可能工号已存在");
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新管理员信息")
    public Result<String> updateAdmin(@PathVariable Long id, @RequestBody @Valid AdminUpdateRequest request) {
        boolean success = adminService.updateAdmin(id, request);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除管理员")
    public Result<String> deleteAdmin(@PathVariable Long id) {
        boolean success = adminService.deleteAdmin(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }
    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    public Result<Map<String, Object>> login(@RequestBody @Valid LoginRequest loginRequest) {
        // 验证角色是否为管理员
        if (!"ADMIN".equalsIgnoreCase(loginRequest.getRole())) {
            return Result.error("角色错误，此接口仅限管理员登录");
        }

        // 调用服务层进行登录验证 - 使用管理员工号作为登录账号
        Admin admin = adminService.login(loginRequest.getUsername(), loginRequest.getPassword(), loginRequest.getRole());

        if (admin != null) {
            // 登录成功，生成 JWT Token
            String token = JwtUtil.generateToken(admin.getId().toString(), admin.getUsername(), loginRequest.getRole(), jwtSecret);
            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("userInfo", admin); // 返回管理员信息
            return Result.success(data);
        } else {
            return Result.error("管理员工号、密码或角色错误");
        }
    }

}