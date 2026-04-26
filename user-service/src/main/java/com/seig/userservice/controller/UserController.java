// user-service/src/main/java/com/seig/userservice/controller/UserController.java (更新)
package com.seig.userservice.controller;

import com.seig.common.domain.dto.LoginRequest;
import com.seig.common.domain.dto.RegisterUserRequest;
import com.seig.common.domain.dto.UpdateProfileRequest;
import com.seig.common.domain.dto.ChangePasswordRequest;
import com.seig.common.domain.po.OrdinaryUser; // PO
import com.seig.common.domain.vo.UserInfoVO; // VO
import com.seig.userservice.service.UserService; // 注入接口

import com.seig.common.util.Result; // 使用 common 模块的统一响应类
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
@RequestMapping("/user")
@Tag(name = "用户管理", description = "用户登录、注册、信息管理等接口")
public class UserController {

    @Autowired
    private UserService userService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public Result<Map<String, Object>> login(@RequestBody @Valid LoginRequest loginRequest) {
        // 调用服务层进行登录验证
        OrdinaryUser user = userService.login(loginRequest.getUsername(), loginRequest.getPassword(),
                loginRequest.getRole());
        if (user != null) {
            // 登录成功，生成 JWT Token
            String token = JwtUtil.generateToken(user.getId().toString(), user.getUsername(), loginRequest.getRole(),
                    jwtSecret);
            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("userInfo", user); // 可以只返回需要的字段
            return Result.success(data);
        } else {
            return Result.error("用户名、密码或角色错误");
        }
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Result<Long> register(@RequestBody @Valid RegisterUserRequest registerRequest) {
        // 调用服务层进行注册
        Long newUserId = userService.registerUser(registerRequest);
        if (newUserId != null) {
            return Result.success("注册成功", newUserId);
        } else {
            return Result.error("注册失败，可能学号已存在");
        }
    }

    @GetMapping("/profile")
    @Operation(summary = "获取当前用户信息")
    public Result<UserInfoVO> getProfile(@RequestHeader("X-User-Id") String userIdStr) { // 从网关传递过来的用户ID
        try {
            Long userId = Long.parseLong(userIdStr);
            UserInfoVO userVO = userService.getUserInfoVOById(userId); // 调用返回 VO 的方法
            if (userVO != null) {
                return Result.success(userVO);
            } else {
                return Result.error("用户不存在");
            }
        } catch (NumberFormatException e) {
            return Result.error("无效的用户ID");
        }
    }

    @PutMapping("/profile")
    @Operation(summary = "更新用户信息")
    public Result<String> updateProfile(@RequestHeader("X-User-Id") String userIdStr,
            @RequestBody @Valid UpdateProfileRequest updateRequest) {
        try {
            Long userId = Long.parseLong(userIdStr);
            boolean success = userService.updateUserInfo(userId, updateRequest);
            if (success) {
                return Result.success("更新成功");
            } else {
                return Result.error("更新失败");
            }
        } catch (NumberFormatException e) {
            return Result.error("无效的用户ID");
        }
    }

    @PutMapping("/profile/password")
    @Operation(summary = "修改密码")
    public Result<String> changePassword(@RequestHeader("X-User-Id") String userIdStr,
            @RequestBody @Valid ChangePasswordRequest changeRequest) {
        try {
            Long userId = Long.parseLong(userIdStr);
            boolean success = userService.changePassword(userId, changeRequest.getOldPassword(),
                    changeRequest.getNewPassword());
            if (success) {
                return Result.success("密码修改成功");
            } else {
                return Result.error("原密码错误或修改失败");
            }
        } catch (NumberFormatException e) {
            return Result.error("无效的用户ID");
        }
    }

    @GetMapping("/statistics")
    @Operation(summary = "获取用户统计数据")
    public Result<com.seig.common.domain.vo.UserStatisticsVO> getUserStatistics() {
        com.seig.common.domain.vo.UserStatisticsVO statistics = userService.getUserStatistics();
        return Result.success(statistics);
    }
}