// user-service/src/main/java/com/seig/userservice/service/impl/AdminServiceImpl.java
package com.seig.userservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.seig.common.domain.dto.AdminCreateRequest;
import com.seig.common.domain.dto.AdminUpdateRequest;
import com.seig.common.domain.po.Admin;
import com.seig.common.domain.vo.AdminInfoVO;
import com.seig.userservice.mapper.AdminMapper;
import com.seig.userservice.service.AdminService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private PasswordEncoder passwordEncoder; // 注入密码编码器

    @Override
    public AdminInfoVO getAdminById(Long id) {
        Admin admin = adminMapper.selectById(id);
        if (admin != null) {
            // 将 PO 转换为 VO
            AdminInfoVO vo = new AdminInfoVO();
            BeanUtils.copyProperties(admin, vo);
            return vo;
        }
        return null; // 或抛出异常
    }

    @Override
    public Long createAdmin(AdminCreateRequest request) {
        // 1. 检查工号是否已存在
        QueryWrapper<Admin> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("admin_code", request.getAdminCode());
        if (adminMapper.selectOne(queryWrapper) != null) {
            // 工号已存在，返回 null 或抛出异常
            System.out.println("Admin code already exists: " + request.getAdminCode());
            return null; // 或 throw new RuntimeException("Admin code already exists");
        }

        // 2. 创建 PO 对象
        Admin admin = new Admin();
        BeanUtils.copyProperties(request, admin);

        // 3. 加密密码
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        admin.setPassword(encodedPassword);

        // 4. 插入数据库
        int rows = adminMapper.insert(admin);
        if (rows > 0) {
            return admin.getId(); // 返回新创建的管理员ID
        }
        return null; // 插入失败
    }

    @Override
    public boolean updateAdmin(Long id, AdminUpdateRequest request) {
        // 1. 检查工号是否与其他管理员冲突 (可选)
        // 这里省略了检查逻辑，实际项目中需要根据ID排除自身来检查

        // 2. 创建 PO 对象
        Admin admin = new Admin();
        admin.setId(id);
        // 复制基本属性，但不包括密码
        admin.setAdminCode(request.getAdminCode());
        admin.setUsername(request.getUsername());
        admin.setPhone(request.getPhone());
        admin.setEmail(request.getEmail());
        admin.setStatus(request.getStatus());

        // 3. 如果更新了密码，则需要加密
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            String encodedPassword = passwordEncoder.encode(request.getPassword());
            admin.setPassword(encodedPassword);
        } else {
            // 如果密码字段为空或未提供，则不更新密码字段
            // MyBatis-Plus 会根据 updateStrategy (默认 not_null) 自动处理
        }

        // 4. 更新数据库
        int rows = adminMapper.updateById(admin);
        return rows > 0;
    }

    @Override
    public Admin login(String adminCode, String rawPassword, String expectedRole) {
        // 验证角色是否为管理员
        if (!"ADMIN".equalsIgnoreCase(expectedRole)) {
            return null; // 角色不是管理员，拒绝登录
        }

        // 1. 根据管理员工号查询管理员
        QueryWrapper<Admin> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("admin_code", adminCode); // 使用工号而不是用户名进行查询
        Admin admin = adminMapper.selectOne(queryWrapper);

        if (admin != null) {
            // 2. 验证密码 (使用 BCrypt 解码)
            if (passwordEncoder.matches(rawPassword, admin.getPassword())) {
                // 3. 验证管理员状态是否正常
                if (admin.getStatus() != null && admin.getStatus() == 1) { // 假设1表示正常状态
                    return admin;
                }
            }
        }
        return null; // 登录失败
    }
    @Override
    public boolean deleteAdmin(Long id) {
        // 1. 逻辑删除或物理删除，这里演示物理删除
        int rows = adminMapper.deleteById(id);
        return rows > 0;
    }
}