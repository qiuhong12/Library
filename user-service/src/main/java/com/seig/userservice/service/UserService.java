
package com.seig.userservice.service;




import com.seig.common.domain.dto.RegisterUserRequest;
import com.seig.common.domain.dto.UpdateProfileRequest;
import com.seig.common.domain.po.OrdinaryUser;
import com.seig.common.domain.vo.UserInfoVO;
import com.seig.userservice.controller.UserController;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户登录
     * @param username 用户名或学号
     * @param rawPassword 明文密码
     * @param expectedRole 期望角色 (USER/ADMIN)
     * @return 登录成功的用户信息，失败返回 null
     */
    OrdinaryUser login(String username, String rawPassword, String expectedRole);

    /**
     * 根据ID获取用户信息
     * @param id 用户ID
     * @return 用户信息
     */
    OrdinaryUser getUserById(Long id);

    /**
     * 更新用户信息
     * @param id 用户ID
     * @param request 更新请求对象 (DTO)
     * @return 更新是否成功
     */
    boolean updateUserInfo(Long id, UpdateProfileRequest request);

    /**
     * 修改用户密码
     * @param id 用户ID
     * @param oldRawPassword 旧明文密码
     * @param newRawPassword 新明文密码
     * @return 修改是否成功
     */
    boolean changePassword(Long id, String oldRawPassword, String newRawPassword);

    /**
     * 用户注册
     * @param request 注册请求 DTO
     * @return 注册成功返回 ID，失败返回 null
     */
    Long registerUser(RegisterUserRequest request);

    /**
     * 根据ID获取用户信息 (VO)
     * @param id 用户ID
     * @return 用户信息 VO
     */
    UserInfoVO getUserInfoVOById(Long id);
    
    /**
     * 获取用户统计数据
     * @return 用户统计数据
     */
    com.seig.common.domain.vo.UserStatisticsVO getUserStatistics();
}