// common/src/main/java/com/seig/common/enums/ReservationStatus.java
package com.seig.common.enums;

import lombok.Getter;

@Getter
public enum ReservationStatus {
    PENDING(1, "待签到"),
    CHECKED_IN(2, "使用中"),
    COMPLETED(3, "已完成"),
    CANCELLED(4, "已取消"),
    EXPIRED(5, "已过期"),
    VIOLATION(6, "违规"), // 新增
    TEMPORARILY_LEFT(7, "暂离"); // 新增

    private final int code;
    private final String desc;

    ReservationStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReservationStatus getByCode(Integer code) {
        for (ReservationStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }
}