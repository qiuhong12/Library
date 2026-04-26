
package com.seig.userservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.seig.common.domain.dto.RegisterUserRequest;
import com.seig.common.domain.dto.UpdateProfileRequest;
import com.seig.common.domain.po.OrdinaryUser;
import com.seig.common.domain.vo.UserInfoVO;

import com.seig.userservice.mapper.OrdinaryUserMapper;
import com.seig.userservice.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service // 标记为 Spring Service Bean，实现 UserService 接口
public class UserServiceImpl implements UserService {

    @Autowired
    private OrdinaryUserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder; // 注入密码编码器

    @Override
    public OrdinaryUser login(String username, String rawPassword, String expectedRole) {
        // 1. 根据用户名查询用户
        QueryWrapper<OrdinaryUser> queryWrapper = new QueryWrapper<>();
        // 假设 username 可以是 student_id 或 username 字段
        queryWrapper.eq("student_id", username).or().eq("username", username);
        OrdinaryUser user = userMapper.selectOne(queryWrapper);

        if (user != null) {
            // 2. 验证密码 (使用 BCrypt 解码)
            if (passwordEncoder.matches(rawPassword, user.getPassword())) {
                // 3. 验证角色 (如果需要，可以比较 user 表中的角色字段与登录时指定的角色)
                // 这里简单假设 user 表没有角色字段，仅依赖登录时的选择
                // 对于毕设，可以简化为只要密码对就返回用户信息
                return user;
            }
        }
        return null; // 登录失败
    }

    @Override
    public OrdinaryUser getUserById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public boolean updateUserInfo(Long id, UpdateProfileRequest request) {
        OrdinaryUser user = new OrdinaryUser();
        user.setId(id);
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setDepartment(request.getDepartment());
        user.setGrade(request.getGrade());
        // 注意：更新时间由 MyBatis-Plus 自动处理 (如果配置了自动填充)
        int rows = userMapper.updateById(user);
        return rows > 0;
    }

    @Override
    public boolean changePassword(Long id, String oldRawPassword, String newRawPassword) {
        // 1. 查询当前用户密码
        OrdinaryUser user = userMapper.selectById(id);
        if (user != null && passwordEncoder.matches(oldRawPassword, user.getPassword())) {
            // 2. 验证旧密码正确后，加密新密码并更新
            String encodedNewPassword = passwordEncoder.encode(newRawPassword);
            user.setPassword(encodedNewPassword);
            int rows = userMapper.updateById(user);
            return rows > 0;
        }
        return false; // 旧密码错误或更新失败
    }
    @Override
    public Long registerUser(RegisterUserRequest request) {
        // 1. 检查学号是否已存在
        QueryWrapper<OrdinaryUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("student_id", request.getStudentId());
        if (userMapper.selectOne(queryWrapper) != null) {
            // 学号已存在，返回 null 或抛出异常
            System.out.println("Student ID already exists: " + request.getStudentId());
            return null; // 或 throw new RuntimeException("Student ID already exists");
        }

        // 2. 创建用户对象
        OrdinaryUser user = new OrdinaryUser();
        BeanUtils.copyProperties(request, user);

        // 3. 加密密码
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        user.setPassword(encodedPassword);

        // 4. 插入数据库
        int rows = userMapper.insert(user);
        if (rows > 0) {
            queryWrapper.eq("student_id", request.getStudentId());
            OrdinaryUser savedUser = userMapper.selectOne(queryWrapper);
            return savedUser != null ? savedUser.getId() : null;
        }
        return null; // 注册失败
    }

    @Override
    public UserInfoVO getUserInfoVOById(Long id) {
        OrdinaryUser user = userMapper.selectById(id);
        if (user != null) {
            // 将 PO 转换为 VO
            UserInfoVO vo = new UserInfoVO();
            BeanUtils.copyProperties(user, vo);

            return vo;
        }
        return null; // 或抛出异常
    }

    @Override
    public com.seig.common.domain.vo.UserStatisticsVO getUserStatistics() {
        com.seig.common.domain.vo.UserStatisticsVO statisticsVO = new com.seig.common.domain.vo.UserStatisticsVO();
        
        // 总用户数
        long totalUsers = userMapper.selectCount(null);
        statisticsVO.setTotalUsers((int) totalUsers);
        
        // 活跃用户数（这里简化为总用户数，实际应该根据最近登录时间判断）
        statisticsVO.setActiveUsers((int) totalUsers);
        
        // 今日新用户数
        java.time.LocalDate today = java.time.LocalDate.now();
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<OrdinaryUser> todayQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        todayQuery.ge("create_time", today.atStartOfDay());
        long newUsersToday = userMapper.selectCount(todayQuery);
        statisticsVO.setNewUsersToday((int) newUsersToday);
        
        // 有违规记录的用户数（这里需要通过信用服务获取，暂时返回0）
        statisticsVO.setUsersWithViolations(0);
        
        // 平均信用分（这里需要通过信用服务获取，暂时返回0）
        statisticsVO.setAverageCreditScore(0);
        
        return statisticsVO;
    }
}