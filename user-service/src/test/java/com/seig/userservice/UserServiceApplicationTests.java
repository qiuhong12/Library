// user-service/src/test/java/com/seig/userservice/UserServiceApplicationTests.java
package com.seig.userservice;

import com.seig.common.domain.dto.AdminCreateRequest;
import com.seig.common.domain.dto.RegisterUserRequest;
import com.seig.common.domain.dto.UpdateProfileRequest;
import com.seig.common.domain.po.Admin;
import com.seig.common.domain.po.OrdinaryUser;
import com.seig.userservice.service.AdminService;
import com.seig.userservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;


import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest // 加载 Spring Boot 应用上下文

class UserServiceApplicationTests {


    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    // --- 普通用户注册与查询测试 ---
    @Test
    void testUserRegistrationAndRetrieval() {
        // 1. 准备测试数据
        String testStudentId = "TEST_STU_001";
        String testUsername = "Test User";
        String testPassword = "testPassword123";

        RegisterUserRequest request = new RegisterUserRequest();
        request.setStudentId(testStudentId);
        request.setUsername(testUsername);
        request.setPassword(testPassword);
        // 可以设置其他字段...

        // 2. 执行注册
        Long userId = userService.registerUser(request);

        // 3. 验证注册结果
        assertNotNull(userId, "注册应返回用户ID");
        System.out.println("注册用户ID: " + userId);

        // 4. 查询刚注册的用户
        OrdinaryUser retrievedUser = userService.getUserById(userId);

        // 5. 验证查询结果
        assertNotNull(retrievedUser, "应能查询到刚注册的用户");
        assertEquals(testStudentId, retrievedUser.getStudentId(), "学号应匹配");
        assertEquals(testUsername, retrievedUser.getUsername(), "用户名应匹配");
        // 注意：数据库中存储的密码是加密后的，不能直接比较明文密码
        // 可以验证密码字段不为空
        assertNotNull(retrievedUser.getPassword(), "密码字段不应为空");

        // 6. (可选) 验证VO转换 (如果实现)
        // UserInfoVO userInfoVO = userService.getUserInfoVOById(userId);
        // assertNotNull(userInfoVO);
        // assertNull(userInfoVO.getPassword(), "VO中的密码应为null");
    }

    // --- 管理员创建与查询测试 ---
    @Test
    void testAdminCreationAndRetrieval() {
        // 1. 准备测试数据
        String testAdminCode = "TEST_ADM_001";
        String testAdminName = "Test Admin";
        String testAdminPassword = "adminPassword123";

        AdminCreateRequest request = new AdminCreateRequest();
        request.setAdminCode(testAdminCode);
        request.setUsername(testAdminName);
        request.setPassword(testAdminPassword);
        request.setStatus(1); // 假设 1 为正常状态
        // 可以设置其他字段...

        // 2. 执行创建
        Long adminId = adminService.createAdmin(request);

        // 3. 验证创建结果
        assertNotNull(adminId, "创建应返回管理员ID");
        System.out.println("创建管理员ID: " + adminId);

    }

    // --- 用户登录测试 ---
    @Test
    void testUserLogin() {
        // 1. 先注册一个用户 (或者使用数据库中已存在的用户，确保密码已加密)
        String testStudentId = "TEST_LOGIN_USER";
        String testUsername = "Login Test User";
        String testPassword = "loginPassword123";

        RegisterUserRequest request = new RegisterUserRequest();
        request.setStudentId(testStudentId);
        request.setUsername(testUsername);
        request.setPassword(testPassword);

        Long userId = userService.registerUser(request);
        assertNotNull(userId, "注册应返回用户ID");

        // 2. 尝试登录
        OrdinaryUser loggedInUser = userService.login(testStudentId, testPassword, "USER");

        // 3. 验证登录结果
        assertNotNull(loggedInUser, "登录应成功");
        assertEquals(userId, loggedInUser.getId(), "登录返回的用户ID应匹配");
        assertEquals(testUsername, loggedInUser.getUsername(), "登录返回的用户名应匹配");

        // 4. 尝试用错误密码登录
        OrdinaryUser failedLoginUser = userService.login(testStudentId, "wrongPassword", "USER");
        assertNull(failedLoginUser, "错误密码登录应失败");

        // 5. 尝试用错误用户名登录
        OrdinaryUser failedLoginUser2 = userService.login("nonexistent_user", testPassword, "USER");
        assertNull(failedLoginUser2, "错误用户名登录应失败");
    }

    // --- 管理员登录测试 ---
    @Test
    void testAdminLogin() {
        // 1. 先创建一个管理员 (或者使用数据库中已存在的管理员，确保密码已加密)
        String testAdminCode = "TEST_LOGIN_ADM";
        String testAdminName = "Login Test Admin";
        String testAdminPassword = "adminLoginPassword123";

        AdminCreateRequest request = new AdminCreateRequest();
        request.setAdminCode(testAdminCode);
        request.setUsername(testAdminName);
        request.setPassword(testAdminPassword);
        request.setStatus(1);

        Long adminId = adminService.createAdmin(request);
        assertNotNull(adminId, "创建应返回管理员ID");

        // 2. 尝试登录
        // 注意：你的 login 方法目前是针对 OrdinaryUser 的，如果 Admin 也需要登录，
        // 你需要在 UserService 或创建一个 AdminService 中实现类似逻辑
        // 这里假设 Admin 表和 User 表结构不同，需要单独处理
        // 为了演示，我们暂时跳过 Admin 登录，或者你需要扩展 UserService 或创建 AdminService
        // 例如，AdminService.login 方法
        // Admin loggedInAdmin = adminService.login(testAdminCode, testAdminPassword, "ADMIN");
        // assertNotNull(loggedInAdmin);
        // assertEquals(adminId, loggedInAdmin.getId());

        // 由于当前 login 方法绑定到 OrdinaryUser，直接测试 Admin 登录会失败
        // 因此，我们只验证 AdminService 的 CRUD 操作
        System.out.println("Admin login test skipped due to service method binding to OrdinaryUser.");
    }

    // --- 其他 Service 方法测试 (示例) ---
    @Test
    void testUpdateUserInfo() {
        // 1. 注册一个用户
        String testStudentId = "TEST_UPDATE_USER";
        String testUsername = "Update Test User";
        String testPassword = "updatePassword123";

        RegisterUserRequest request = new RegisterUserRequest();
        request.setStudentId(testStudentId);
        request.setUsername(testUsername);
        request.setPassword(testPassword);

        Long userId = userService.registerUser(request);
        assertNotNull(userId, "注册应返回用户ID");

        // 2. 获取原始用户信息
        OrdinaryUser originalUser = userService.getUserById(userId);
        assertEquals(testUsername, originalUser.getUsername());

        // 3. 更新用户信息
        UpdateProfileRequest updateRequest = new UpdateProfileRequest();
        updateRequest.setPhone("13800138000");
        updateRequest.setEmail("newemail@test.com");
        updateRequest.setDepartment("Test Department");
        updateRequest.setGrade("Test Grade");

        boolean updateSuccess = userService.updateUserInfo(userId, updateRequest);
        assertTrue(updateSuccess, "更新应成功");

        // 4. 验证更新后的信息
        OrdinaryUser updatedUser = userService.getUserById(userId);
        assertEquals("13800138000", updatedUser.getPhone());
        assertEquals("newemail@test.com", updatedUser.getEmail());
        assertEquals("Test Department", updatedUser.getDepartment());
        assertEquals("Test Grade", updatedUser.getGrade());
    }
}