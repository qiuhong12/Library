
package com.seig.userservice.service;

import com.seig.common.domain.dto.AdminCreateRequest;
import com.seig.common.domain.dto.AdminUpdateRequest;
import com.seig.common.domain.po.Admin;
import com.seig.common.domain.vo.AdminInfoVO;

public interface AdminService {

    /**
     * 根据ID获取管理员信息
     * @param id 管理员ID
     * @return 管理员信息 VO
     */
    AdminInfoVO getAdminById(Long id);

    /**
     * 管理员登录
     * @param adminCode 管理员工号
     * @param rawPassword 明文密码
     * @param expectedRole 期望角色 (ADMIN)
     * @return 登录成功的管理员信息，失败返回 null
     */
    Admin login(String adminCode, String rawPassword, String expectedRole);

    /**
     * 创建新管理员
     * @param request 创建请求 DTO
     * @return 创建成功返回 ID，失败返回 null
     */
    Long createAdmin(AdminCreateRequest request);

    /**
     * 更新管理员信息
     * @param id 管理员ID
     * @param request 更新请求 DTO
     * @return 更新是否成功
     */
    boolean updateAdmin(Long id, AdminUpdateRequest request);

    /**
     * 删除管理员
     * @param id 管理员ID
     * @return 删除是否成功
     */
    boolean deleteAdmin(Long id);
}