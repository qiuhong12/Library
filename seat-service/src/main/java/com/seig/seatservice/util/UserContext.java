// seat-service/src/main/java/com/seig/seatservice/util/UserContext.java
package com.seig.seatservice.util;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


import jakarta.servlet.http.HttpServletRequest;

/**
 * 从请求上下文获取用户信息的工具类
 * 注意：这依赖于网关将用户信息放入请求头
 */
public class UserContext {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_NAME_HEADER = "X-User-Name";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    public static Long getUserId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String userIdStr = request.getHeader(USER_ID_HEADER);
        if (userIdStr != null) {
            try {
                return Long.parseLong(userIdStr);
            } catch (NumberFormatException e) {
                // 日志记录错误
                System.err.println("Failed to parse User ID from header: " + userIdStr);
                return null;
            }
        }
        return null; // 或抛出异常
    }

    public static String getUserName() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        return request.getHeader(USER_NAME_HEADER);
    }

    public static String getUserRole() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        return request.getHeader(USER_ROLE_HEADER);
    }
}