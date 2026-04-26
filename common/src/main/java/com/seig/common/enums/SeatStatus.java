// common/src/main/java/com/seig/common/enums/SeatStatus.java
package com.seig.common.enums;

import lombok.Getter;

/**
 * 座位状态枚举
 * 对应数据库 seat.status 字段
 */

@Getter
public enum SeatStatus {
    AVAILABLE(1, "空闲"),
    RESERVED(2, "预约未签到"),
    IN_USE(3, "使用中"),
    LEAVING(4, "离座中（临时离开）"),
    MAINTENANCE(5, "维修中"),
    UNAVAILABLE(6, "不可用");

    private final Integer status;
    private final String desc;

    SeatStatus(Integer status, String desc) {
        this.status = status;
        this.desc = desc;
    }

    public static String getDescByCode(Integer code) {
        for (SeatStatus status : SeatStatus.values()) {
            if (status.status.equals(code)) {
                return status.desc;
            }
        }
        return "未知状态";
    }
}